package io.github.zkr8000.invoicehub.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class IdempotentConsumerTest {

  private final ProcessedMessageRepository repository = mock(ProcessedMessageRepository.class);
  private final IdempotentConsumer consumer = new IdempotentConsumer(repository, Clock.systemUTC());

  @Test
  void theFirstDeliveryIsRecorded() {
    UUID eventId = UUID.randomUUID();

    assertThat(consumer.firstDelivery(eventId, "invoice-matching")).isTrue();

    verify(repository).save(any(ProcessedMessage.class));
  }

  @Test
  void aRedeliveryIsRecognised() {
    UUID eventId = UUID.randomUUID();
    when(repository.existsById(new ProcessedMessage.Key(eventId, "invoice-matching")))
        .thenReturn(true);

    assertThat(consumer.firstDelivery(eventId, "invoice-matching")).isFalse();

    verify(repository, never()).save(any());
  }

  @Test
  void eachConsumerSeesTheEventOnce() {
    UUID eventId = UUID.randomUUID();
    when(repository.existsById(new ProcessedMessage.Key(eventId, "invoice-matching")))
        .thenReturn(true);

    assertThat(consumer.firstDelivery(eventId, "notification")).isTrue();
  }
}
