package io.github.zkr8000.invoicehub.intake.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * A supplier invoice as received. It is either {@link InvoiceStatus#RECEIVED} (consistent, handed
 * over to matching) or {@link InvoiceStatus#REJECTED} with the reasons; both are kept for audit.
 */
public final class Invoice {

  private final InvoiceId id;
  private final InvoiceContent content;
  private final InvoiceStatus status;
  private final List<ValidationError> rejectionReasons;
  private final Instant receivedAt;

  private Invoice(
      InvoiceId id,
      InvoiceContent content,
      InvoiceStatus status,
      List<ValidationError> rejectionReasons,
      Instant receivedAt) {
    this.id = Objects.requireNonNull(id, "id");
    this.content = Objects.requireNonNull(content, "content");
    this.status = Objects.requireNonNull(status, "status");
    this.rejectionReasons = List.copyOf(rejectionReasons);
    this.receivedAt = Objects.requireNonNull(receivedAt, "receivedAt");
  }

  /** Checks the content and returns the invoice, received or rejected. */
  public static Invoice receive(
      InvoiceId id,
      InvoiceContent content,
      InvoiceValidator validator,
      Instant receivedAt,
      LocalDate today) {
    List<ValidationError> errors = validator.validate(content, today);
    InvoiceStatus status = errors.isEmpty() ? InvoiceStatus.RECEIVED : InvoiceStatus.REJECTED;
    return new Invoice(id, content, status, errors, receivedAt);
  }

  /** Rebuilds an invoice from storage, without checking it again. */
  public static Invoice restore(
      InvoiceId id,
      InvoiceContent content,
      InvoiceStatus status,
      List<ValidationError> rejectionReasons,
      Instant receivedAt) {
    return new Invoice(id, content, status, rejectionReasons, receivedAt);
  }

  public boolean isReceived() {
    return status == InvoiceStatus.RECEIVED;
  }

  public InvoiceId id() {
    return id;
  }

  public InvoiceContent content() {
    return content;
  }

  public InvoiceStatus status() {
    return status;
  }

  public List<ValidationError> rejectionReasons() {
    return rejectionReasons;
  }

  public Instant receivedAt() {
    return receivedAt;
  }
}
