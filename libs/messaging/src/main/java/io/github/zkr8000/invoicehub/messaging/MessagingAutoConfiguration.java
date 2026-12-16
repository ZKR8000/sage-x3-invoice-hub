package io.github.zkr8000.invoicehub.messaging;

import java.time.Clock;
import java.time.Duration;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration;
import org.springframework.context.annotation.Bean;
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
                new TopicPartition(consumerRecord.topic() + ".dlt", consumerRecord.partition()));
    var backOff = new ExponentialBackOff(1_000, 2.0);
    backOff.setMaxElapsedTime(300_000);
    var handler = new DefaultErrorHandler(recoverer, backOff);
    handler.addNotRetryableExceptions(
        tools.jackson.core.JacksonException.class, IllegalArgumentException.class);
    return handler;
  }
}
