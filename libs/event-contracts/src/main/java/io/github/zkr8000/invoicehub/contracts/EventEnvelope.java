package io.github.zkr8000.invoicehub.contracts;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Common envelope of every event. Consumers record {@code eventId} to ignore redeliveries; the
 * Kafka record key is {@code invoiceId}, so the events of one invoice are read in order.
 */
public record EventEnvelope<T>(
    UUID eventId,
    String eventType,
    int version,
    Instant occurredAt,
    UUID invoiceId,
    String correlationId,
    T payload) {

  public EventEnvelope {
    Objects.requireNonNull(eventId, "eventId");
    Objects.requireNonNull(eventType, "eventType");
    Objects.requireNonNull(occurredAt, "occurredAt");
    Objects.requireNonNull(invoiceId, "invoiceId");
    Objects.requireNonNull(payload, "payload");
  }

  public static <T> EventEnvelope<T> create(
      String eventType, UUID invoiceId, String correlationId, Instant now, T payload) {
    return new EventEnvelope<>(
        UUID.randomUUID(), eventType, 1, now, invoiceId, correlationId, payload);
  }
}
