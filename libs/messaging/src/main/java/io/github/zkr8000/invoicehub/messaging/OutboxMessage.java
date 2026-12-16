package io.github.zkr8000.invoicehub.messaging;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** An event waiting to be published, written in the same transaction as the change it reports. */
@Entity
@Table(name = "outbox_message")
public class OutboxMessage {

  private static final int MAX_ERROR_LENGTH = 1000;

  @Id private UUID id;

  @Column(nullable = false)
  private String topic;

  @Column(name = "message_key", nullable = false)
  private String messageKey;

  @Column(name = "event_type", nullable = false)
  private String eventType;

  @Column(nullable = false, columnDefinition = "text")
  private String payload;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "published_at")
  private Instant publishedAt;

  @Column(nullable = false)
  private int attempts;

  @Column(name = "last_error")
  private String lastError;

  protected OutboxMessage() {}

  OutboxMessage(
      UUID id,
      String topic,
      String messageKey,
      String eventType,
      String payload,
      Instant createdAt) {
    this.id = id;
    this.topic = topic;
    this.messageKey = messageKey;
    this.eventType = eventType;
    this.payload = payload;
    this.createdAt = createdAt;
  }

  void markPublished(Instant when) {
    this.publishedAt = when;
    this.attempts++;
    this.lastError = null;
  }

  void markFailed(String error) {
    this.attempts++;
    this.lastError =
        error == null || error.length() <= MAX_ERROR_LENGTH
            ? error
            : error.substring(0, MAX_ERROR_LENGTH);
  }

  public UUID getId() {
    return id;
  }

  public String getTopic() {
    return topic;
  }

  public String getMessageKey() {
    return messageKey;
  }

  public String getEventType() {
    return eventType;
  }

  public String getPayload() {
    return payload;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getPublishedAt() {
    return publishedAt;
  }

  public int getAttempts() {
    return attempts;
  }

  public String getLastError() {
    return lastError;
  }
}
