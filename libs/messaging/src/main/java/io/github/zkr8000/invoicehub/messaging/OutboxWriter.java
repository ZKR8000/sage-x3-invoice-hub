package io.github.zkr8000.invoicehub.messaging;

import io.github.zkr8000.invoicehub.contracts.EventEnvelope;
import java.time.Clock;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records an event to publish. Must run inside the transaction of the business change: the event is
 * then published if and only if the change is committed.
 */
public class OutboxWriter {

  private final OutboxRepository repository;
  private final EventSerializer serializer;
  private final Clock clock;

  OutboxWriter(OutboxRepository repository, EventSerializer serializer, Clock clock) {
    this.repository = repository;
    this.serializer = serializer;
    this.clock = clock;
  }

  @Transactional(propagation = Propagation.MANDATORY)
  public void append(String topic, EventEnvelope<?> envelope) {
    repository.save(
        new OutboxMessage(
            envelope.eventId(),
            topic,
            envelope.invoiceId().toString(),
            envelope.eventType(),
            serializer.write(envelope),
            clock.instant()));
  }
}
