package io.github.zkr8000.invoicehub.intake.adapter.in.web;

import io.github.zkr8000.invoicehub.intake.domain.Invoice;
import io.github.zkr8000.invoicehub.intake.domain.InvoiceContent;
import io.github.zkr8000.invoicehub.intake.domain.InvoiceStatus;
import io.github.zkr8000.invoicehub.intake.domain.ValidationError;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** What the API returns for an invoice. */
public record InvoiceResponse(
    UUID id,
    InvoiceStatus status,
    String supplierSiren,
    String supplierName,
    String invoiceNumber,
    LocalDate issueDate,
    LocalDate dueDate,
    String currency,
    BigDecimal totalExclVat,
    BigDecimal totalVat,
    BigDecimal totalInclVat,
    int lineCount,
    Instant receivedAt,
    List<ValidationError> rejectionReasons) {

  static InvoiceResponse from(Invoice invoice) {
    InvoiceContent c = invoice.content();
    return new InvoiceResponse(
        invoice.id().value(),
        invoice.status(),
        c.supplierSiren(),
        c.supplierName(),
        c.invoiceNumber(),
        c.issueDate(),
        c.dueDate(),
        c.currency(),
        c.totalExclVat(),
        c.totalVat(),
        c.totalInclVat(),
        c.lines().size(),
        invoice.receivedAt(),
        invoice.rejectionReasons());
  }
}
