package io.github.zkr8000.invoicehub.notification.application;

import io.github.zkr8000.invoicehub.contracts.InvoiceDisputedV1;
import io.github.zkr8000.invoicehub.contracts.InvoicePostingFailedV1;
import io.github.zkr8000.invoicehub.notification.application.port.in.DispatchUseCase;
import io.github.zkr8000.invoicehub.notification.application.port.in.FindNotificationsUseCase;
import io.github.zkr8000.invoicehub.notification.application.port.in.NotifyUseCase;
import io.github.zkr8000.invoicehub.notification.application.port.out.MailGateway;
import io.github.zkr8000.invoicehub.notification.application.port.out.NotificationRepository;
import io.github.zkr8000.invoicehub.notification.application.port.out.RecipientDirectory;
import io.github.zkr8000.invoicehub.notification.domain.DeliveryPolicy;
import io.github.zkr8000.invoicehub.notification.domain.Notification;
import io.github.zkr8000.invoicehub.notification.domain.NotificationKind;
import io.github.zkr8000.invoicehub.notification.domain.NotificationStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

public class NotificationService
    implements NotifyUseCase, DispatchUseCase, FindNotificationsUseCase {

  private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

  private final NotificationRepository notifications;
  private final RecipientDirectory recipients;
  private final MailGateway mail;
  private final MessageComposer composer;
  private final DeliveryPolicy policy;
  private final Supplier<UUID> ids;
  private final Clock clock;
  private final int batchSize;

  public NotificationService(
      NotificationRepository notifications,
      RecipientDirectory recipients,
      MailGateway mail,
      MessageComposer composer,
      DeliveryPolicy policy,
      Supplier<UUID> ids,
      Clock clock,
      int batchSize) {
    this.notifications = notifications;
    this.recipients = recipients;
    this.mail = mail;
    this.composer = composer;
    this.policy = policy;
    this.ids = ids;
    this.clock = clock;
    this.batchSize = batchSize;
  }

  /** The buyer of the order decides; without a known address, accounts payable forwards it. */
  @Override
  @Transactional
  public void disputed(UUID invoiceId, InvoiceDisputedV1 event) {
    Optional<String> buyer = Optional.ofNullable(event.buyerCode()).flatMap(recipients::buyer);
    String note =
        buyer.isPresent()
            ? null
            : "Aucune adresse n'est connue pour l'acheteur "
                + (event.buyerCode() == null ? "(inconnu)" : event.buyerCode())
                + " : merci de transmettre ce message.";
    var message = composer.dispute(invoiceId, event, note);
    queue(
        invoiceId,
        NotificationKind.DISPUTE_TO_DECIDE,
        buyer.orElse(recipients.accountsPayable()),
        message);
  }

  @Override
  @Transactional
  public void postingFailed(UUID invoiceId, InvoicePostingFailedV1 event) {
    queue(
        invoiceId,
        NotificationKind.POSTING_REFUSED,
        recipients.accountsPayable(),
        composer.postingRefused(invoiceId, event));
  }

  @Override
  @Transactional
  public int dispatchDue() {
    Instant now = clock.instant();
    int sent = 0;
    for (Notification notification : notifications.lockDue(now, batchSize)) {
      try {
        mail.send(notification.recipient(), notification.subject(), notification.body());
        notification.sent(now);
        sent++;
      } catch (MailDeliveryException e) {
        notification.failed(e.getMessage(), now, policy);
        if (notification.status() == NotificationStatus.ABANDONED) {
          log.error(
              "Notification {} for invoice {} abandoned after {} attempts: {}",
              notification.id(),
              notification.invoiceId(),
              notification.attempts(),
              e.getMessage());
        } else {
          log.warn(
              "Notification {} not sent, next attempt at {}: {}",
              notification.id(),
              notification.nextAttemptAt(),
              e.getMessage());
        }
      }
      notifications.update(notification);
    }
    return sent;
  }

  @Override
  @Transactional(readOnly = true)
  public List<Notification> forInvoice(UUID invoiceId) {
    return notifications.findByInvoice(invoiceId);
  }

  private void queue(
      UUID invoiceId, NotificationKind kind, String recipient, MessageComposer.Message message) {
    notifications.add(
        Notification.pending(
            ids.get(),
            invoiceId,
            kind,
            recipient,
            message.subject(),
            message.body(),
            clock.instant()));
    log.info("{} notification queued for invoice {}", kind, invoiceId);
  }
}
