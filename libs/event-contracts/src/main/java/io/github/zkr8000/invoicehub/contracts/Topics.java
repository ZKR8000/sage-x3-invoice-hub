package io.github.zkr8000.invoicehub.contracts;

/** Kafka topic names. The version suffix changes only with a breaking change of the payload. */
public final class Topics {

  public static final String INVOICE_RECEIVED = "invoice.received.v1";
  public static final String INVOICE_MATCHED = "invoice.matched.v1";
  public static final String INVOICE_DISPUTED = "invoice.disputed.v1";
  public static final String INVOICE_POSTED = "invoice.posted.v1";
  public static final String INVOICE_POSTING_FAILED = "invoice.posting-failed.v1";

  private Topics() {}
}
