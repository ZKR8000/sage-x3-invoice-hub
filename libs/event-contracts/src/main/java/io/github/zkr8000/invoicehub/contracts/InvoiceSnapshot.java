package io.github.zkr8000.invoicehub.contracts;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * The invoice as it travels between services: what intake read and validated, what matching checks
 * and what the connector posts into Sage X3. Amounts have two decimals.
 */
public record InvoiceSnapshot(
    String supplierSiren,
    String supplierName,
    String buyerSiren,
    String invoiceNumber,
    LocalDate issueDate,
    LocalDate dueDate,
    String currency,
    BigDecimal totalExclVat,
    BigDecimal totalVat,
    BigDecimal totalInclVat,
    List<Line> lines) {

  public InvoiceSnapshot {
    lines = List.copyOf(lines);
  }

  /** One invoice line. {@code orderNumber} and {@code orderLineNumber} may be null. */
  public record Line(
      int lineNumber,
      String itemCode,
      String description,
      BigDecimal quantity,
      BigDecimal unitNetPrice,
      BigDecimal lineNetAmount,
      BigDecimal vatRate,
      String orderNumber,
      Integer orderLineNumber) {}
}
