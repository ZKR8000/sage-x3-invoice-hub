package io.github.zkr8000.invoicehub.kernel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class MoneyTest {

  @Test
  void roundsHalfUpToTheCent() {
    assertThat(Money.of("10.005", "EUR").rounded()).isEqualTo(Money.of("10.01", "EUR"));
    assertThat(Money.of("10.004", "EUR").rounded()).isEqualTo(Money.of("10.00", "EUR"));
  }

  @Test
  void comparesValuesIgnoringScale() {
    assertThat(Money.of("10.0", "EUR").isSameAmountAs(Money.of("10.00", "EUR"))).isTrue();
  }

  @Test
  void addsAndMultiplies() {
    Money line = Money.of("12.50", "EUR").times(new BigDecimal("3"));
    assertThat(line.plus(Money.of("0.50", "EUR")).rounded()).isEqualTo(Money.of("38.00", "EUR"));
  }

  @Test
  void refusesToMixCurrencies() {
    assertThatIllegalArgumentException()
        .isThrownBy(() -> Money.of("1", "EUR").plus(Money.of("1", "USD")))
        .withMessageContaining("Currency mismatch");
  }
}
