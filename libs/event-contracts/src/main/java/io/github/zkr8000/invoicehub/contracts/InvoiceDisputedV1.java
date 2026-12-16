package io.github.zkr8000.invoicehub.contracts;

import java.math.BigDecimal;
import java.util.List;

/** Published by invoice-matching when at least one line does not match. */
public record InvoiceDisputedV1(
    String supplierSiren, String invoiceNumber, String buyerCode, List<Discrepancy> discrepancies) {

  public static final String TYPE = "invoice.disputed";

  public InvoiceDisputedV1 {
    discrepancies = List.copyOf(discrepancies);
  }

  /**
   * One reason. {@code expected}, {@code actual} and {@code variancePercent} are filled when they
   * apply to the kind.
   */
  public record Discrepancy(
      Integer lineNumber,
      DiscrepancyKind kind,
      BigDecimal expected,
      BigDecimal actual,
      BigDecimal variancePercent,
      String message) {}

  public enum DiscrepancyKind {
    PRICE_ABOVE_TOLERANCE,
    QUANTITY_ABOVE_RECEIVED,
    SUPPLIER_MISMATCH,
    ORDER_NOT_FOUND,
    ORDER_LINE_NOT_FOUND,
    NO_ORDER_REFERENCE
  }
}
