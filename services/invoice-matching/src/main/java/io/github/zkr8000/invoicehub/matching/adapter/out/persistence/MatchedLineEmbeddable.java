package io.github.zkr8000.invoicehub.matching.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
class MatchedLineEmbeddable {

  @Column(name = "invoice_line_number", nullable = false)
  int invoiceLineNumber;

  @Column(name = "order_number", nullable = false)
  String orderNumber;

  @Column(name = "order_line_number", nullable = false)
  int orderLineNumber;
}
