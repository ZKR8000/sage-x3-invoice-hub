package io.github.zkr8000.invoicehub.notification.adapter.out.persistence;

import io.github.zkr8000.invoicehub.notification.application.port.out.NotificationRepository;
import io.github.zkr8000.invoicehub.notification.domain.Notification;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaNotificationRepository implements NotificationRepository {

  private final SpringDataNotificationRepository jpa;

  JpaNotificationRepository(SpringDataNotificationRepository jpa) {
    this.jpa = jpa;
  }

  @Override
  public void add(Notification notification) {
    var entity = new NotificationJpaEntity();
    entity.id = notification.id();
    entity.invoiceId = notification.invoiceId();
    entity.kind = notification.kind();
    entity.recipient = notification.recipient();
    entity.subject = notification.subject();
    entity.body = notification.body();
    entity.createdAt = notification.createdAt();
    copyState(notification, entity);
    jpa.save(entity);
  }

  @Override
  public List<Notification> lockDue(Instant now, int limit) {
    return jpa.lockDue(now, limit).stream().map(JpaNotificationRepository::toDomain).toList();
  }

  @Override
  public void update(Notification notification) {
    var entity =
        jpa.findById(notification.id())
            .orElseThrow(() -> new IllegalStateException("No notification " + notification.id()));
    copyState(notification, entity);
  }

  @Override
  public List<Notification> findByInvoice(UUID invoiceId) {
    return jpa.findByInvoiceIdOrderByCreatedAt(invoiceId).stream()
        .map(JpaNotificationRepository::toDomain)
        .toList();
  }

  private static void copyState(Notification n, NotificationJpaEntity e) {
    e.status = n.status();
    e.attempts = n.attempts();
    e.nextAttemptAt = n.nextAttemptAt();
    e.sentAt = n.sentAt();
    e.lastError = n.lastError();
  }

  private static Notification toDomain(NotificationJpaEntity e) {
    return Notification.restore(
        e.id,
        e.invoiceId,
        e.kind,
        e.recipient,
        e.subject,
        e.body,
        e.createdAt,
        e.status,
        e.attempts,
        e.nextAttemptAt,
        e.sentAt,
        e.lastError);
  }
}
