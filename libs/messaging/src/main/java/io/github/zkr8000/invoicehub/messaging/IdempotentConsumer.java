package io.github.zkr8000.invoicehub.messaging;

import java.time.Clock;
import java.util.UUID;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Guards a consumer against redelivered events. Call {@link #firstDelivery} inside the transaction
 * that applies the event: if the transaction rolls back, the event is not marked as processed.
 */
public class IdempotentConsumer {

  private final ProcessedMessageRepository repository;
  private final Clock clock;

  IdempotentConsumer(ProcessedMessageRepository repository, Clock clock) {
    this.repository = repository;
    this.clock = clock;
  }

  /**
   * Marks the event as processed by {@code consumer}.
   *
   * @return {@code true} the first time, {@code false} if this consumer already processed it
   */
  @Transactional(propagation = Propagation.MANDATORY)
  public boolean firstDelivery(UUID eventId, String consumer) {
    var key = new ProcessedMessage.Key(eventId, consumer);
    if (repository.existsById(key)) {
      return false;
    }
    repository.save(new ProcessedMessage(eventId, consumer, clock.instant()));
    return true;
  }
}
