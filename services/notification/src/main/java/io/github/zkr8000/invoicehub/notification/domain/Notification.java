package io.github.zkr8000.invoicehub.notification.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * One e-mail to send. It is stored before it is sent, so that a mail server outage delays it
 * without losing it and without holding the Kafka consumer.
 */
public final class Notification {

  private static final int MAX_ERROR_LENGTH = 1000;

  private final UUID id;
  private final UUID invoiceId;
  private final NotificationKind kind;
  private final String recipient;
  private final String subject;
  private final String body;
  private final Instant createdAt;
  private NotificationStatus status;
  private int attempts;
  private Instant nextAttemptAt;
  private Instant sentAt;
  private String lastError;

  private Notification(
      UUID id,
      UUID invoiceId,
      NotificationKind kind,
      String recipient,
      String subject,
      String body,
      Instant createdAt,
      NotificationStatus status,
      int attempts,
      Instant nextAttemptAt,
      Instant sentAt,
      String lastError) {
    this.id = Objects.requireNonNull(id, "id");
    this.invoiceId = Objects.requireNonNull(invoiceId, "invoiceId");
    this.kind = Objects.requireNonNull(kind, "kind");
    this.recipient = Objects.requireNonNull(recipient, "recipient");
    this.subject = Objects.requireNonNull(subject, "subject");
    this.body = Objects.requireNonNull(body, "body");
    this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    this.status = Objects.requireNonNull(status, "status");
    this.attempts = attempts;
    this.nextAttemptAt = nextAttemptAt;
    this.sentAt = sentAt;
    this.lastError = lastError;
  }

  public static Notification pending(
      UUID id,
      UUID invoiceId,
      NotificationKind kind,
      String recipient,
      String subject,
      String body,
      Instant now) {
    return new Notification(
        id,
        invoiceId,
        kind,
        recipient,
        subject,
        body,
        now,
        NotificationStatus.PENDING,
        0,
        now,
        null,
        null);
  }

  public static Notification restore(
      UUID id,
      UUID invoiceId,
      NotificationKind kind,
      String recipient,
      String subject,
      String body,
      Instant createdAt,
      NotificationStatus status,
      int attempts,
      Instant nextAttemptAt,
      Instant sentAt,
      String lastError) {
    return new Notification(
        id,
        invoiceId,
        kind,
        recipient,
        subject,
        body,
        createdAt,
        status,
        attempts,
        nextAttemptAt,
        sentAt,
        lastError);
  }

  public void sent(Instant now) {
    requirePending();
    attempts++;
    status = NotificationStatus.SENT;
    sentAt = now;
    nextAttemptAt = null;
    lastError = null;
  }

  public void failed(String error, Instant now, DeliveryPolicy policy) {
    requirePending();
    attempts++;
    lastError = error == null ? "unknown error" : truncate(error);
    if (attempts >= policy.maxAttempts()) {
      status = NotificationStatus.ABANDONED;
      nextAttemptAt = null;
    } else {
      nextAttemptAt = now.plus(policy.delayAfter(attempts));
    }
  }

  private void requirePending() {
    if (status != NotificationStatus.PENDING) {
      throw new IllegalStateException("Notification " + id + " is " + status);
    }
  }

  private static String truncate(String error) {
    return error.length() <= MAX_ERROR_LENGTH ? error : error.substring(0, MAX_ERROR_LENGTH);
  }

  public UUID id() {
    return id;
  }

  public UUID invoiceId() {
    return invoiceId;
  }

  public NotificationKind kind() {
    return kind;
  }

  public String recipient() {
    return recipient;
  }

  public String subject() {
    return subject;
  }

  public String body() {
    return body;
  }

  public Instant createdAt() {
    return createdAt;
  }

  public NotificationStatus status() {
    return status;
  }

  public int attempts() {
    return attempts;
  }

  public Instant nextAttemptAt() {
    return nextAttemptAt;
  }

  public Instant sentAt() {
    return sentAt;
  }

  public String lastError() {
    return lastError;
  }
}
