package io.github.zkr8000.invoicehub.x3connector.domain;

/** Outcome of handing an invoice to Sage X3. An outage is not an outcome: it is retried. */
public enum PostingStatus {
  POSTED,
  REJECTED
}
