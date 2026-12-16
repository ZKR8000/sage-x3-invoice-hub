package io.github.zkr8000.invoicehub.x3connector.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * The purchase invoice to create in Sage X3, in the hub's words. The gateway translates it into the
 * fields of the Sage X3 folder.
 *
 * @param supplierInvoiceNumber the supplier's own number, kept by Sage X3 as the supplier reference
 *     and used to find a document that already exists
 */
public record PurchaseInvoiceDraft(
    String supplierCode,
    String supplierInvoiceNumber,
    LocalDate invoiceDate,
    LocalDate dueDate,
    String currency,
    BigDecimal totalExclVat,
    BigDecimal totalInclVat,
    List<Line> lines) {

  public PurchaseInvoiceDraft {
    Objects.requireNonNull(supplierCode, "supplierCode");
    Objects.requireNonNull(supplierInvoiceNumber, "supplierInvoiceNumber");
    Objects.requireNonNull(invoiceDate, "invoiceDate");
    Objects.requireNonNull(currency, "currency");
    lines = List.copyOf(lines);
    if (lines.isEmpty()) {
      throw new IllegalArgumentException("A purchase invoice has at least one line");
    }
  }

  /** One line, tied to the order line it invoices. */
  public record Line(
      String itemCode,
      BigDecimal quantity,
      BigDecimal unitNetPrice,
      String taxCode,
      String orderNumber,
      Integer orderLineNumber) {}
}
