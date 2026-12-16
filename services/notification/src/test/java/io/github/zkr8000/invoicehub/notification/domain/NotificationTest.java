package io.github.zkr8000.invoicehub.notification.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class NotificationTest {

  private static final Instant NOW = Instant.parse("2026-12-16T10:00:00Z");
  private static final DeliveryPolicy POLICY =
      new DeliveryPolicy(4, Duration.ofMinutes(1), Duration.ofMinutes(3));

  private final Notification notification =
      Notification.pending(
          UUID.randomUUID(),
          UUID.randomUUID(),
          NotificationKind.DISPUTE_TO_DECIDE,
          "acheteur@demo.invalid",
          "Sujet",
          "Corps",
          NOW);

  @Test
  void isDueAsSoonAsItIsCreated() {
    assertThat(notification.status()).isEqualTo(NotificationStatus.PENDING);
    assertThat(notification.nextAttemptAt()).isEqualTo(NOW);
  }

  @Test
  void waitsLongerAfterEachFailureUpToTheLongestDelay() {
    notification.failed("refused", NOW, POLICY);
    assertThat(notification.nextAttemptAt()).isEqualTo(NOW.plus(Duration.ofMinutes(1)));
    notification.failed("refused", NOW, POLICY);
    assertThat(notification.nextAttemptAt()).isEqualTo(NOW.plus(Duration.ofMinutes(2)));
    notification.failed("refused", NOW, POLICY);
    assertThat(notification.nextAttemptAt()).isEqualTo(NOW.plus(Duration.ofMinutes(3)));
    assertThat(notification.lastError()).isEqualTo("refused");
  }

  @Test
  void isAbandonedAfterTheLastAttempt() {
    for (int i = 0; i < 4; i++) {
      notification.failed("refused", NOW, POLICY);
    }

    assertThat(notification.status()).isEqualTo(NotificationStatus.ABANDONED);
    assertThat(notification.nextAttemptAt()).isNull();
    assertThatThrownBy(() -> notification.sent(NOW)).isInstanceOf(IllegalStateException.class);
  }

  @Test
  void aSentNotificationForgetsItsLastError() {
    notification.failed("refused", NOW, POLICY);

    notification.sent(NOW.plusSeconds(60));

    assertThat(notification.status()).isEqualTo(NotificationStatus.SENT);
    assertThat(notification.attempts()).isEqualTo(2);
    assertThat(notification.lastError()).isNull();
  }
}
