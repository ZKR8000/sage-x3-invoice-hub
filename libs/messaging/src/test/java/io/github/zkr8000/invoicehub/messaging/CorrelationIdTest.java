package io.github.zkr8000.invoicehub.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

class CorrelationIdTest {

  @AfterEach
  void clear() {
    CorrelationId.clear();
  }

  @Test
  void keepsTheIdOfTheCurrentRequestInTheLoggingContext() {
    CorrelationId.set("abc-123");

    assertThat(CorrelationId.currentOrNew()).isEqualTo("abc-123");
    assertThat(MDC.get(CorrelationId.MDC_KEY)).isEqualTo("abc-123");
  }

  @Test
  void makesUpAnIdWhenThereIsNone() {
    CorrelationId.set(" ");

    assertThat(CorrelationId.currentOrNew()).matches("[0-9a-f-]{36}");
    assertThat(MDC.get(CorrelationId.MDC_KEY)).isNull();
  }
}
