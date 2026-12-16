package io.github.zkr8000.invoicehub.notification.adapter.in.web;

import io.github.zkr8000.invoicehub.notification.domain.Notification;
import io.github.zkr8000.invoicehub.notification.domain.NotificationKind;
import io.github.zkr8000.invoicehub.notification.domain.NotificationStatus;
import java.time.Instant;
import java.util.UUID;

record NotificationResponse(
    UUID id,
    NotificationKind kind,
    String recipient,
    String subject,
    NotificationStatus status,
    int attempts,
    Instant createdAt,
    Instant sentAt,
    Instant nextAttemptAt,
    String lastError) {

  static NotificationResponse of(Notification n) {
    return new NotificationResponse(
        n.id(),
        n.kind(),
        n.recipient(),
        n.subject(),
        n.status(),
        n.attempts(),
        n.createdAt(),
        n.sentAt(),
        n.nextAttemptAt(),
        n.lastError());
  }
}
