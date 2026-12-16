package io.github.zkr8000.invoicehub.contracts;

import java.util.List;

/**
 * Published by invoice-matching when every line matches its order and receipt, or when a buyer
 * accepted a dispute. Carries the invoice so that the connector can post it without another call.
 */
public record InvoiceMatchedV1(
    InvoiceSnapshot invoice,
    String supplierCode,
    String buyerCode,
    List<MatchedLine> lines,
    boolean acceptedByBuyer) {

  public static final String TYPE = "invoice.matched";

  public InvoiceMatchedV1 {
    lines = List.copyOf(lines);
  }

  public record MatchedLine(int lineNumber, String orderNumber, int orderLineNumber) {}
}
