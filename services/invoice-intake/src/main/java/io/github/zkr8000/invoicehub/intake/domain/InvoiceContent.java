package io.github.zkr8000.invoicehub.intake.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * What a supplier invoice says, as read from the document, before any check. Identifiers are kept
 * as text so that an invalid one can still be stored and reported.
 */
public record InvoiceContent(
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
    List<InvoiceLine> lines) {

  public InvoiceContent {
    lines = lines == null ? List.of() : List.copyOf(lines);
  }
}
