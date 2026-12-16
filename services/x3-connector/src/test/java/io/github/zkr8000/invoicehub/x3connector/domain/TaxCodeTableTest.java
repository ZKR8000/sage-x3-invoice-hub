package io.github.zkr8000.invoicehub.x3connector.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TaxCodeTableTest {

  private final TaxCodeTable table =
      new TaxCodeTable(Map.of(new BigDecimal("20"), "NOR", new BigDecimal("5.5"), "RED"));

  @Test
  void comparesRatesByValue() {
    assertThat(table.codeFor(new BigDecimal("20.00"))).isEqualTo("NOR");
    assertThat(table.codeFor(new BigDecimal("5.50"))).isEqualTo("RED");
  }

  @Test
  void refusesARateWithoutCode() {
    assertThatThrownBy(() -> table.codeFor(new BigDecimal("7")))
        .isInstanceOf(UnmappedVatRateException.class)
        .hasMessageContaining("7 %");
  }
}
