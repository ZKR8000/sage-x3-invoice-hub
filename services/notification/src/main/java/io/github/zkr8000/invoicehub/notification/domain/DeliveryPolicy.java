package io.github.zkr8000.invoicehub.notification.domain;

import java.time.Duration;

/**
 * How often a failed e-mail is tried again: the delay doubles from {@code firstDelay} up to {@code
 * maxDelay}, and the notification is abandoned after {@code maxAttempts}.
 */
public record DeliveryPolicy(int maxAttempts, Duration firstDelay, Duration maxDelay) {

  public static final DeliveryPolicy DEFAULT =
      new DeliveryPolicy(8, Duration.ofMinutes(1), Duration.ofHours(1));

  public DeliveryPolicy {
    if (maxAttempts < 1) {
      throw new IllegalArgumentException("At least one attempt");
    }
    if (firstDelay.isNegative() || maxDelay.compareTo(firstDelay) < 0) {
      throw new IllegalArgumentException("0 <= firstDelay <= maxDelay");
    }
  }

  /** Delay before the attempt that follows failed attempt number {@code failedAttempts}. */
  Duration delayAfter(int failedAttempts) {
    Duration delay = firstDelay;
    for (int i = 1; i < failedAttempts && delay.compareTo(maxDelay) < 0; i++) {
      delay = delay.multipliedBy(2);
    }
    return delay.compareTo(maxDelay) > 0 ? maxDelay : delay;
  }
}
