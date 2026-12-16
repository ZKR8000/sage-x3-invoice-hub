package io.github.zkr8000.invoicehub.intake.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;

@Embeddable
class InvoiceLineEmbeddable {

  @Column(name = "line_number", nullable = false)
  int lineNumber;

  @Column(name = "item_code")
  String itemCode;

  String description;

  BigDecimal quantity;

  @Column(name = "unit_net_price")
  BigDecimal unitNetPrice;

  @Column(name = "line_net_amount")
  BigDecimal lineNetAmount;

  @Column(name = "vat_rate")
  BigDecimal vatRate;

  @Column(name = "order_number")
  String orderNumber;

  @Column(name = "order_line_number")
  Integer orderLineNumber;
}
