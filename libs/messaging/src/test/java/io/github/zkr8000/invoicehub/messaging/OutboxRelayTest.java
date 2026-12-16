package io.github.zkr8000.invoicehub.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

class OutboxRelayTest {

  private static final Instant NOW = Instant.parse("2026-12-16T10:00:00Z");

  private final OutboxRepository repository = mock(OutboxRepository.class);

  @SuppressWarnings("unchecked")
  private final KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);

  private final OutboxRelay relay =
      new OutboxRelay(
          repository, kafka, Clock.fixed(NOW, ZoneOffset.UTC), 100, Duration.ofSeconds(1));

  @Test
  void publishesPendingMessagesInOrderAndMarksThemPublished() {
    var first = message("first");
    var second = message("second");
    when(repository.lockPending(100)).thenReturn(List.of(first, second));
    when(kafka.send(ArgumentMatchers.<ProducerRecord<String, String>>any()))
        .thenReturn(succeeded());

    relay.relay();

    assertThat(first.getPublishedAt()).isEqualTo(NOW);
    assertThat(second.getPublishedAt()).isEqualTo(NOW);
    verify(kafka, times(2)).send(ArgumentMatchers.<ProducerRecord<String, String>>any());
  }

  @Test
  void stopsAtTheFirstFailureSoThatLaterEventsAreNotPublishedBeforeIt() {
    var first = message("first");
    var second = message("second");
    when(repository.lockPending(100)).thenReturn(List.of(first, second));
    when(kafka.send(ArgumentMatchers.<ProducerRecord<String, String>>any()))
        .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker down")));

    relay.relay();

    assertThat(first.getPublishedAt()).isNull();
    assertThat(first.getAttempts()).isEqualTo(1);
    assertThat(first.getLastError()).contains("broker down");
    assertThat(second.getAttempts()).isZero();
    verify(kafka, times(1)).send(ArgumentMatchers.<ProducerRecord<String, String>>any());
  }

  private static OutboxMessage message(String payload) {
    return new OutboxMessage(
        UUID.randomUUID(), "invoice.received.v1", "key", "invoice.received", payload, NOW);
  }

  private static CompletableFuture<SendResult<String, String>> succeeded() {
    return CompletableFuture.completedFuture(null);
  }
}
