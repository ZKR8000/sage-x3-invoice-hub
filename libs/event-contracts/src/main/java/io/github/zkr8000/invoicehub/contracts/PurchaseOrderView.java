package io.github.zkr8000.invoicehub.contracts;

import java.math.BigDecimal;
import java.util.List;

/**
 * Response of {@code GET /internal/v1/purchase-orders/{number}} on x3-connector: a purchase order
 * in the hub's terms, with what was received and already invoiced on each line. The example in
 * {@code contracts/http/purchase-order-CF26000123.json} is checked by the provider and served to
 * the consumer's tests.
 */
public record PurchaseOrderView(
    String orderNumber,
    String supplierSiren,
    String supplierCode,
    String buyerCode,
    String currency,
    List<Line> lines) {

  public PurchaseOrderView {
    lines = List.copyOf(lines);
  }

  public record Line(
      int lineNumber,
      String itemCode,
      BigDecimal netPrice,
      BigDecimal orderedQuantity,
      BigDecimal receivedQuantity,
      BigDecimal invoicedQuantity) {}
}
