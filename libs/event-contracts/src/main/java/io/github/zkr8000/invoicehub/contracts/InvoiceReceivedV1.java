package io.github.zkr8000.invoicehub.contracts;

/** Published by invoice-intake once an invoice is parsed, valid and not a duplicate. */
public record InvoiceReceivedV1(InvoiceSnapshot invoice) {

  public static final String TYPE = "invoice.received";
}
