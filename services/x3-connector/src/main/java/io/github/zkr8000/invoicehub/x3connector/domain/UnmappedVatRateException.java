package io.github.zkr8000.invoicehub.x3connector.domain;

import java.math.BigDecimal;

/** The VAT rate of a line has no tax code in the Sage X3 folder. */
public class UnmappedVatRateException extends RuntimeException {

  public UnmappedVatRateException(BigDecimal rate) {
    super(
        "No Sage X3 tax code is configured for the VAT rate "
            + rate.stripTrailingZeros().toPlainString()
            + " %");
  }
}
