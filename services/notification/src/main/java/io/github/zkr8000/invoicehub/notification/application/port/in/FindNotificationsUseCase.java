package io.github.zkr8000.invoicehub.notification.application.port.in;

import io.github.zkr8000.invoicehub.notification.domain.Notification;
import java.util.List;
import java.util.UUID;

public interface FindNotificationsUseCase {

  List<Notification> forInvoice(UUID invoiceId);
}
