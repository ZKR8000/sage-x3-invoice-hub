package io.github.zkr8000.invoicehub.matching.domain;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** The parts of a supplier invoice that matching checks. */
public record SupplierInvoice(
    UUID invoiceId, String supplierSiren, String invoiceNumber, List<Line> lines) {

  public SupplierInvoice {
    lines = List.copyOf(lines);
  }

  /** An invoice line; {@code orderNumber} and {@code orderLineNumber} may be null. */
  public record Line(
      int lineNumber,
      BigDecimal quantity,
      BigDecimal unitNetPrice,
      String orderNumber,
      Integer orderLineNumber) {}
}
