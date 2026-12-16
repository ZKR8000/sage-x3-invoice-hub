package io.github.zkr8000.invoicehub.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OutboxMessageTest {

  private final OutboxMessage message =
      new OutboxMessage(UUID.randomUUID(), "t", "k", "e", "{}", Instant.EPOCH);

  @Test
  void keepsAShortenedErrorAndCountsAttempts() {
    message.markFailed("x".repeat(5_000));

    assertThat(message.getLastError()).hasSize(1_000);
    assertThat(message.getAttempts()).isEqualTo(1);
  }

  @Test
  void aPublishedMessageForgetsItsLastError() {
    message.markFailed("broker down");

    message.markPublished(Instant.EPOCH.plusSeconds(1));

    assertThat(message.getPublishedAt()).isEqualTo(Instant.EPOCH.plusSeconds(1));
    assertThat(message.getLastError()).isNull();
    assertThat(message.getAttempts()).isEqualTo(2);
  }
}
