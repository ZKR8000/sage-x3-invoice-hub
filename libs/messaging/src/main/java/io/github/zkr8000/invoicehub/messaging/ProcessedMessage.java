package io.github.zkr8000.invoicehub.messaging;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Remembers that a consumer has handled an event, so that a redelivery changes nothing. */
@Entity
@Table(name = "processed_message")
@IdClass(ProcessedMessage.Key.class)
class ProcessedMessage {

  @Id
  @Column(name = "event_id")
  private UUID eventId;

  @Id private String consumer;

  @Column(name = "processed_at", nullable = false)
  private Instant processedAt;

  protected ProcessedMessage() {}

  ProcessedMessage(UUID eventId, String consumer, Instant processedAt) {
    this.eventId = eventId;
    this.consumer = consumer;
    this.processedAt = processedAt;
  }

  record Key(UUID eventId, String consumer) implements Serializable {
    Key() {
      this(null, null);
    }
  }
}
