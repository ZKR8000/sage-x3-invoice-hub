package io.github.zkr8000.invoicehub.matching.domain;

import java.util.List;
import java.util.Optional;

/** A purchase order as matching needs it, with receipts and invoicing to date. */
public record PurchaseOrder(
    String orderNumber,
    String supplierSiren,
    String supplierCode,
    String buyerCode,
    List<OrderLine> lines) {

  public PurchaseOrder {
    lines = List.copyOf(lines);
  }

  public Optional<OrderLine> line(int lineNumber) {
    return lines.stream().filter(l -> l.lineNumber() == lineNumber).findFirst();
  }
}
