package io.github.zkr8000.invoicehub.contracts;

import java.util.List;

/** Kafka topic names. The version suffix changes only with a breaking change of the payload. */
public final class Topics {

  public static final String INVOICE_RECEIVED = "invoice.received.v1";
  public static final String INVOICE_MATCHED = "invoice.matched.v1";
  public static final String INVOICE_DISPUTED = "invoice.disputed.v1";
  public static final String INVOICE_POSTED = "invoice.posted.v1";
  public static final String INVOICE_POSTING_FAILED = "invoice.posting-failed.v1";

  /** Every topic of the hub, without the dead-letter topics. */
  public static final List<String> ALL =
      List.of(
          INVOICE_RECEIVED,
          INVOICE_MATCHED,
          INVOICE_DISPUTED,
          INVOICE_POSTED,
          INVOICE_POSTING_FAILED);

  private static final String DEAD_LETTER_SUFFIX = ".dlt";

  private Topics() {}

  /** Where records of {@code topic} that keep failing are parked. */
  public static String deadLetter(String topic) {
    return topic + DEAD_LETTER_SUFFIX;
  }
}
