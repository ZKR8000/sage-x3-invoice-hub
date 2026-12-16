package io.github.zkr8000.invoicehub.x3connector.domain;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * VAT rate to Sage X3 tax code. Tax codes belong to each Sage X3 folder, so the table comes from
 * configuration; rates are compared by value (20 and 20.00 are the same rate).
 */
public final class TaxCodeTable {

  private final Map<BigDecimal, String> codes = new TreeMap<>();

  public TaxCodeTable(Map<BigDecimal, String> codes) {
    Objects.requireNonNull(codes, "codes")
        .forEach((rate, code) -> this.codes.put(rate.stripTrailingZeros(), code));
  }

  public String codeFor(BigDecimal vatRate) {
    String code = codes.get(Objects.requireNonNull(vatRate, "vatRate").stripTrailingZeros());
    if (code == null) {
      throw new UnmappedVatRateException(vatRate);
    }
    return code;
  }
}
