package io.github.zkr8000.invoicehub.notification.application.port.out;

import io.github.zkr8000.invoicehub.notification.domain.Notification;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface NotificationRepository {

  void add(Notification notification);

  /**
   * Pending notifications due at {@code now}, locked for the current transaction and skipped by the
   * other instances.
   */
  List<Notification> lockDue(Instant now, int limit);

  void update(Notification notification);

  List<Notification> findByInvoice(UUID invoiceId);
}
