package io.github.zkr8000.invoicehub.contracts;

/**
 * Published by x3-connector when Sage X3 refuses the document for a business reason. Outages are
 * not failures: they are retried.
 */
public record InvoicePostingFailedV1(
    String supplierSiren, String invoiceNumber, String buyerCode, String reason, String x3Message) {

  public static final String TYPE = "invoice.posting-failed";
}
