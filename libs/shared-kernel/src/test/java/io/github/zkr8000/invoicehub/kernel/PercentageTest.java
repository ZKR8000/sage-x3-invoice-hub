package io.github.zkr8000.invoicehub.kernel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PercentageTest {

  @Test
  void computesTheVarianceAgainstTheReference() {
    assertThat(Percentage.variance(new BigDecimal("10.30"), new BigDecimal("10.00")))
        .isEqualTo(Percentage.of("3.00"));
    assertThat(Percentage.variance(new BigDecimal("9.50"), new BigDecimal("10.00")))
        .isEqualTo(Percentage.of("-5.00"));
  }

  @Test
  void comparesValues() {
    assertThat(Percentage.of("2.01").isGreaterThan(Percentage.of("2"))).isTrue();
    assertThat(Percentage.of("2.00").isGreaterThan(Percentage.of("2"))).isFalse();
  }

  @Test
  void refusesAZeroReference() {
    assertThatIllegalArgumentException()
        .isThrownBy(() -> Percentage.variance(BigDecimal.ONE, BigDecimal.ZERO));
  }
}
