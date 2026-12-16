package io.github.zkr8000.invoicehub.messaging;

import io.github.zkr8000.invoicehub.contracts.Topics;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.util.backoff.ExponentialBackOff;
import tools.jackson.databind.json.JsonMapper;

/**
 * Wires the outbox, the idempotent consumer guard and the dead letter error handler into every
 * service that has this library on its classpath. Entities and repositories of this package are
 * registered through {@link AutoConfigurationPackage}.
 *
 * <p>Runs after the Kafka and Jackson auto-configurations: the relay and the error handler are
 * conditional on the {@code KafkaTemplate} those create.
 */
@AutoConfiguration(after = {KafkaAutoConfiguration.class, JacksonAutoConfiguration.class})
@AutoConfigurationPackage
@EnableScheduling
public class MessagingAutoConfiguration {

  @Bean
  @ConditionalOnMissingBean
  Clock clock() {
    return Clock.systemUTC();
  }

  @Bean
  EventSerializer eventSerializer(JsonMapper jsonMapper) {
    return new EventSerializer(jsonMapper);
  }

  @Bean
  OutboxWriter outboxWriter(OutboxRepository repository, EventSerializer serializer, Clock clock) {
    return new OutboxWriter(repository, serializer, clock);
  }

  @Bean
  @ConditionalOnBean(KafkaTemplate.class)
  @ConditionalOnProperty(
      name = "invoicehub.messaging.outbox.relay-enabled",
      havingValue = "true",
      matchIfMissing = true)
  OutboxRelay outboxRelay(
      OutboxRepository repository,
      KafkaTemplate<String, String> kafkaTemplate,
      Clock clock,
      @Value("${invoicehub.messaging.outbox.batch-size:100}") int batchSize,
      @Value("${invoicehub.messaging.outbox.send-timeout:PT10S}") Duration sendTimeout) {
    return new OutboxRelay(repository, kafkaTemplate, clock, batchSize, sendTimeout);
  }

  /**
   * Declares every topic and its dead-letter topic, so that a broker with automatic topic creation
   * off works and partitions are chosen, not defaulted. A dead-letter topic has as many partitions
   * as its topic (a parked record keeps its partition) and is kept longer, to leave time to replay
   * it. Declaring a topic that exists changes nothing.
   */
  @Bean
  @ConditionalOnBean(KafkaTemplate.class)
  KafkaAdmin.NewTopics invoiceHubTopics(
      @Value("${invoicehub.messaging.topics.partitions:3}") int partitions,
      @Value("${invoicehub.messaging.topics.replicas:1}") short replicas,
      @Value("${invoicehub.messaging.topics.dead-letter-retention:P14D}")
          Duration deadLetterRetention) {
    var topics = new ArrayList<NewTopic>();
    for (String topic : Topics.ALL) {
      topics.add(TopicBuilder.name(topic).partitions(partitions).replicas(replicas).build());
      topics.add(
          TopicBuilder.name(Topics.deadLetter(topic))
              .partitions(partitions)
              .replicas(replicas)
              .config(
                  TopicConfig.RETENTION_MS_CONFIG, String.valueOf(deadLetterRetention.toMillis()))
              .build());
    }
    return new KafkaAdmin.NewTopics(topics.toArray(NewTopic[]::new));
  }

  @Bean
  IdempotentConsumer idempotentConsumer(ProcessedMessageRepository repository, Clock clock) {
    return new IdempotentConsumer(repository, clock);
  }

  /**
   * Retries a failing record with exponential backoff (1 s, 2 s, 4 s… up to 5 minutes in total),
   * then sends it to {@code <topic>.dlt} with the exception in the headers. Messages that can never
   * succeed (unreadable JSON, invalid payload) skip the retries.
   */
  @Bean
  @ConditionalOnBean(KafkaTemplate.class)
  @ConditionalOnMissingBean(CommonErrorHandler.class)
  CommonErrorHandler deadLetterErrorHandler(KafkaTemplate<String, String> kafkaTemplate) {
    var recoverer =
        new DeadLetterPublishingRecoverer(
            kafkaTemplate,
            (consumerRecord, exception) ->
                new TopicPartition(
                    Topics.deadLetter(consumerRecord.topic()), consumerRecord.partition()));
    var backOff = new ExponentialBackOff(1_000, 2.0);
    backOff.setMaxElapsedTime(300_000);
    var handler = new DefaultErrorHandler(recoverer, backOff);
    handler.addNotRetryableExceptions(
        tools.jackson.core.JacksonException.class, IllegalArgumentException.class);
    return handler;
  }
}
