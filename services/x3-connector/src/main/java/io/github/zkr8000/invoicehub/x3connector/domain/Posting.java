package io.github.zkr8000.invoicehub.x3connector.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * What became of a matched invoice in Sage X3. Written once: a posted invoice stays posted and a
 * rejected one waits for a person to correct it in Sage X3 or at the supplier.
 */
public final class Posting {

  private final UUID invoiceId;
  private final String supplierSiren;
  private final String supplierInvoiceNumber;
  private final String supplierCode;
  private final String buyerCode;
  private final PostingStatus status;
  private final String x3DocumentNumber;
  private final String rejectionReason;
  private final String x3Message;
  private final Instant recordedAt;

  private Posting(
      UUID invoiceId,
      String supplierSiren,
      String supplierInvoiceNumber,
      String supplierCode,
      String buyerCode,
      PostingStatus status,
      String x3DocumentNumber,
      String rejectionReason,
      String x3Message,
      Instant recordedAt) {
    this.invoiceId = Objects.requireNonNull(invoiceId, "invoiceId");
    this.supplierSiren = Objects.requireNonNull(supplierSiren, "supplierSiren");
    this.supplierInvoiceNumber = Objects.requireNonNull(supplierInvoiceNumber, "invoiceNumber");
    this.supplierCode = supplierCode;
    this.buyerCode = buyerCode;
    this.status = Objects.requireNonNull(status, "status");
    this.x3DocumentNumber = x3DocumentNumber;
    this.rejectionReason = rejectionReason;
    this.x3Message = x3Message;
    this.recordedAt = Objects.requireNonNull(recordedAt, "recordedAt");
  }

  public static Posting posted(
      UUID invoiceId,
      String supplierSiren,
      String supplierInvoiceNumber,
      String supplierCode,
      String buyerCode,
      String x3DocumentNumber,
      Instant postedAt) {
    if (x3DocumentNumber == null || x3DocumentNumber.isBlank()) {
      throw new IllegalArgumentException("A posted invoice has a Sage X3 document number");
    }
    return new Posting(
        invoiceId,
        supplierSiren,
        supplierInvoiceNumber,
        supplierCode,
        buyerCode,
        PostingStatus.POSTED,
        x3DocumentNumber,
        null,
        null,
        postedAt);
  }

  public static Posting rejected(
      UUID invoiceId,
      String supplierSiren,
      String supplierInvoiceNumber,
      String supplierCode,
      String buyerCode,
      String reason,
      String x3Message,
      Instant rejectedAt) {
    return new Posting(
        invoiceId,
        supplierSiren,
        supplierInvoiceNumber,
        supplierCode,
        buyerCode,
        PostingStatus.REJECTED,
        null,
        Objects.requireNonNull(reason, "reason"),
        x3Message,
        rejectedAt);
  }

  /** Rebuilds a posting read from storage. */
  public static Posting restore(
      UUID invoiceId,
      String supplierSiren,
      String supplierInvoiceNumber,
      String supplierCode,
      String buyerCode,
      PostingStatus status,
      String x3DocumentNumber,
      String rejectionReason,
      String x3Message,
      Instant recordedAt) {
    return new Posting(
        invoiceId,
        supplierSiren,
        supplierInvoiceNumber,
        supplierCode,
        buyerCode,
        status,
        x3DocumentNumber,
        rejectionReason,
        x3Message,
        recordedAt);
  }

  public UUID invoiceId() {
    return invoiceId;
  }

  public String supplierSiren() {
    return supplierSiren;
  }

  public String supplierInvoiceNumber() {
    return supplierInvoiceNumber;
  }

  public String supplierCode() {
    return supplierCode;
  }

  public String buyerCode() {
    return buyerCode;
  }

  public PostingStatus status() {
    return status;
  }

  public String x3DocumentNumber() {
    return x3DocumentNumber;
  }

  public String rejectionReason() {
    return rejectionReason;
  }

  public String x3Message() {
    return x3Message;
  }

  public Instant recordedAt() {
    return recordedAt;
  }
}
