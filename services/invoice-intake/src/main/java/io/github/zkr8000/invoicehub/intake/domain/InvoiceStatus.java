package io.github.zkr8000.invoicehub.intake.domain;

public enum InvoiceStatus {
  /** Readable, consistent and not a duplicate: handed over to matching. */
  RECEIVED,
  /** Readable but inconsistent: kept with its reasons, not handed over. */
  REJECTED
}
