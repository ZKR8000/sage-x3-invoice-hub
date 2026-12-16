package io.github.zkr8000.invoicehub.matching.domain;

import java.math.BigDecimal;

public record OrderLine(
    int lineNumber,
    String itemCode,
    BigDecimal netPrice,
    BigDecimal orderedQuantity,
    BigDecimal receivedQuantity,
    BigDecimal invoicedQuantity) {

  /** Quantity received and not yet invoiced: the most a new invoice may charge. */
  public BigDecimal invoiceableQuantity() {
    return receivedQuantity.subtract(invoicedQuantity).max(BigDecimal.ZERO);
  }
}
