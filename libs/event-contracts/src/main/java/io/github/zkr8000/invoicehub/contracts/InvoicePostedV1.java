package io.github.zkr8000.invoicehub.contracts;

import java.time.Instant;

/** Published by x3-connector once the purchase invoice exists in Sage X3. */
public record InvoicePostedV1(
    String supplierSiren, String invoiceNumber, String x3DocumentNumber, Instant postedAt) {

  public static final String TYPE = "invoice.posted";
}
