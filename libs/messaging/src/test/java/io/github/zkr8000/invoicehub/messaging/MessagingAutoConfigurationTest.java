package io.github.zkr8000.invoicehub.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import io.github.zkr8000.invoicehub.contracts.Topics;
import java.time.Duration;
import java.util.Map;
import java.util.stream.Collectors;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DefaultErrorHandler;
import tools.jackson.databind.json.JsonMapper;

/** What a service gets by having the library on its classpath. */
class MessagingAutoConfigurationTest {

  private final ApplicationContextRunner runner =
      new ApplicationContextRunner()
          .withConfiguration(AutoConfigurations.of(MessagingAutoConfiguration.class))
          .withBean(JsonMapper.class, () -> JsonMapper.builder().build())
          .withBean(OutboxRepository.class, () -> mock(OutboxRepository.class))
          .withBean(ProcessedMessageRepository.class, () -> mock(ProcessedMessageRepository.class));

  private final ApplicationContextRunner withKafka =
      runner.withBean(KafkaTemplate.class, () -> mock(KafkaTemplate.class));

  @Test
  void declaresEveryTopicWithItsDeadLetterTopic() {
    Map<String, NewTopic> topics =
        TopicDeclarations.all(3, (short) 1, Duration.ofDays(14)).stream()
            .collect(Collectors.toMap(NewTopic::name, topic -> topic));

    assertThat(topics).hasSize(Topics.ALL.size() * 2);
    for (String topic : Topics.ALL) {
      assertThat(topics.get(topic).numPartitions()).isEqualTo(3);
      NewTopic deadLetter = topics.get(Topics.deadLetter(topic));
      assertThat(deadLetter.numPartitions()).isEqualTo(3);
      assertThat(deadLetter.configs())
          .containsEntry(
              TopicConfig.RETENTION_MS_CONFIG, String.valueOf(Duration.ofDays(14).toMillis()));
    }
  }

  @Test
  void wiresTheRelayAndTheDeadLetterErrorHandler() {
    withKafka.run(context -> {
      assertThat(context).hasSingleBean(OutboxRelay.class);
      assertThat(context).hasSingleBean(OutboxWriter.class);
      assertThat(context).hasSingleBean(IdempotentConsumer.class);
      assertThat(context.getBean(CommonErrorHandler.class)).isInstanceOf(DefaultErrorHandler.class);
    });
  }

  @Test
  void theRelayCanBeSwitchedOff() {
    withKafka
        .withPropertyValues("invoicehub.messaging.outbox.relay-enabled=false")
        .run(context -> assertThat(context).doesNotHaveBean(OutboxRelay.class));
  }

  @Test
  void withoutKafkaOnlyTheWriterSideIsWired() {
    runner.run(context -> {
      assertThat(context).hasSingleBean(OutboxWriter.class);
      assertThat(context).doesNotHaveBean(OutboxRelay.class);
      assertThat(context).doesNotHaveBean(KafkaAdmin.NewTopics.class);
    });
  }
}
