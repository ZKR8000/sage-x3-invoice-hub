package io.github.zkr8000.invoicehub.notification.adapter.out.persistence;

import io.github.zkr8000.invoicehub.notification.domain.NotificationKind;
import io.github.zkr8000.invoicehub.notification.domain.NotificationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notification")
class NotificationJpaEntity {

  @Id UUID id;

  @Column(name = "invoice_id", nullable = false)
  UUID invoiceId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  NotificationKind kind;

  @Column(nullable = false)
  String recipient;

  @Column(nullable = false)
  String subject;

  @Column(nullable = false)
  String body;

  @Column(name = "created_at", nullable = false)
  Instant createdAt;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  NotificationStatus status;

  @Column(nullable = false)
  int attempts;

  @Column(name = "next_attempt_at")
  Instant nextAttemptAt;

  @Column(name = "sent_at")
  Instant sentAt;

  @Column(name = "last_error")
  String lastError;
}
