package io.github.zkr8000.invoicehub.notification.application;

import static io.github.zkr8000.invoicehub.notification.NotificationFixtures.disputed;
import static io.github.zkr8000.invoicehub.notification.NotificationFixtures.postingFailed;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.zkr8000.invoicehub.notification.application.port.out.MailGateway;
import io.github.zkr8000.invoicehub.notification.application.port.out.NotificationRepository;
import io.github.zkr8000.invoicehub.notification.application.port.out.RecipientDirectory;
import io.github.zkr8000.invoicehub.notification.domain.DeliveryPolicy;
import io.github.zkr8000.invoicehub.notification.domain.Notification;
import io.github.zkr8000.invoicehub.notification.domain.NotificationKind;
import io.github.zkr8000.invoicehub.notification.domain.NotificationStatus;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class NotificationServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-16T10:00:00Z");

  private final InMemoryNotifications notifications = new InMemoryNotifications();
  private final RecordingMail mail = new RecordingMail();
  private final NotificationService service =
      new NotificationService(
          notifications,
          new RecipientDirectory() {
            @Override
            public Optional<String> buyer(String buyerCode) {
              return "ACH01".equals(buyerCode)
                  ? Optional.of("acheteur@demo.invalid")
                  : Optional.empty();
            }

            @Override
            public String accountsPayable() {
              return "compta@demo.invalid";
            }
          },
          mail,
          new MessageComposer(),
          new DeliveryPolicy(2, Duration.ofMinutes(1), Duration.ofMinutes(10)),
          UUID::randomUUID,
          Clock.fixed(NOW, ZoneOffset.UTC),
          20);

  @Test
  void aDisputeGoesToTheBuyerOfTheOrder() {
    service.disputed(UUID.randomUUID(), disputed("ACH01"));

    assertThat(notifications.all.values())
        .singleElement()
        .satisfies(n -> {
          assertThat(n.recipient()).isEqualTo("acheteur@demo.invalid");
          assertThat(n.kind()).isEqualTo(NotificationKind.DISPUTE_TO_DECIDE);
        });
  }

  @Test
  void aDisputeForAnUnknownBuyerGoesToAccountsPayableWithANote() {
    service.disputed(UUID.randomUUID(), disputed("ACH99"));

    assertThat(notifications.all.values())
        .singleElement()
        .satisfies(n -> {
          assertThat(n.recipient()).isEqualTo("compta@demo.invalid");
          assertThat(n.body()).contains("Aucune adresse n'est connue pour l'acheteur ACH99");
        });
  }

  @Test
  void queuesWithoutSendingThenSendsWhenDispatched() {
    service.postingFailed(UUID.randomUUID(), postingFailed());
    assertThat(mail.sent).isEmpty();

    int sent = service.dispatchDue();

    assertThat(sent).isEqualTo(1);
    assertThat(mail.sent).containsExactly("compta@demo.invalid");
    assertThat(notifications.all.values()).allMatch(n -> n.status() == NotificationStatus.SENT);
  }

  @Test
  void aMailServerOutageDelaysThenAbandons() {
    service.postingFailed(UUID.randomUUID(), postingFailed());
    mail.down = true;

    service.dispatchDue();
    Notification afterFirst = notifications.all.values().iterator().next();
    assertThat(afterFirst.status()).isEqualTo(NotificationStatus.PENDING);
    assertThat(afterFirst.nextAttemptAt()).isEqualTo(NOW.plus(Duration.ofMinutes(1)));

    notifications.forceDue();
    service.dispatchDue();
    assertThat(notifications.all.values().iterator().next().status())
        .isEqualTo(NotificationStatus.ABANDONED);
  }

  private static final class RecordingMail implements MailGateway {
    final List<String> sent = new ArrayList<>();
    boolean down;

    @Override
    public void send(String recipient, String subject, String body) {
      if (down) {
        throw new MailDeliveryException("Connection refused", null);
      }
      sent.add(recipient);
    }
  }

  private static final class InMemoryNotifications implements NotificationRepository {
    final Map<UUID, Notification> all = new LinkedHashMap<>();
    private boolean ignoreSchedule;

    void forceDue() {
      ignoreSchedule = true;
    }

    @Override
    public void add(Notification notification) {
      all.put(notification.id(), notification);
    }

    @Override
    public List<Notification> lockDue(Instant now, int limit) {
      return all.values().stream()
          .filter(n -> n.status() == NotificationStatus.PENDING)
          .filter(n -> ignoreSchedule || !n.nextAttemptAt().isAfter(now))
          .limit(limit)
          .toList();
    }

    @Override
    public void update(Notification notification) {
      all.put(notification.id(), notification);
    }

    @Override
    public List<Notification> findByInvoice(UUID invoiceId) {
      return all.values().stream().filter(n -> n.invoiceId().equals(invoiceId)).toList();
    }
  }
}
