package io.github.zkr8000.invoicehub.matching.domain;

import io.github.zkr8000.invoicehub.kernel.Percentage;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * Three-way match: each invoice line against its purchase order line (price, supplier) and against
 * the goods received and not yet invoiced (quantity).
 *
 * <p>Quantities are added up per order line, so that two invoice lines charging the same order line
 * together cannot exceed what was received.
 */
public class ThreeWayMatcher {

  private final MatchingPolicy policy;

  public ThreeWayMatcher(MatchingPolicy policy) {
    this.policy = policy;
  }

  /**
   * Checks every line of the invoice against its order line and the goods received.
   *
   * @param ordersByNumber looks up a purchase order; called once per order number
   */
  public MatchOutcome match(
      SupplierInvoice invoice, Function<String, Optional<PurchaseOrder>> ordersByNumber) {
    Map<String, Optional<PurchaseOrder>> orders = new LinkedHashMap<>();
    List<Discrepancy> discrepancies = new ArrayList<>();
    List<MatchOutcome.MatchedLine> matched = new ArrayList<>();
    Map<String, BigDecimal> quantityByOrderLine = new HashMap<>();
    Map<String, Boolean> supplierChecked = new HashMap<>();

    for (SupplierInvoice.Line line : invoice.lines()) {
      if (line.orderNumber() == null || line.orderLineNumber() == null) {
        discrepancies.add(
            new Discrepancy(
                line.lineNumber(),
                DiscrepancyKind.NO_ORDER_REFERENCE,
                null,
                null,
                null,
                "Line %d refers to no purchase order line".formatted(line.lineNumber())));
        continue;
      }
      Optional<PurchaseOrder> order = orders.computeIfAbsent(line.orderNumber(), ordersByNumber);
      if (order.isEmpty()) {
        discrepancies.add(
            new Discrepancy(
                line.lineNumber(),
                DiscrepancyKind.ORDER_NOT_FOUND,
                null,
                null,
                null,
                "Purchase order %s does not exist".formatted(line.orderNumber())));
        continue;
      }
      PurchaseOrder po = order.get();
      if (supplierChecked.putIfAbsent(po.orderNumber(), Boolean.TRUE) == null
          && !po.supplierSiren().equals(invoice.supplierSiren())) {
        discrepancies.add(
            new Discrepancy(
                null,
                DiscrepancyKind.SUPPLIER_MISMATCH,
                null,
                null,
                null,
                "Order %s belongs to supplier %s, the invoice comes from %s"
                    .formatted(po.orderNumber(), po.supplierSiren(), invoice.supplierSiren())));
      }
      Optional<OrderLine> orderLine = po.line(line.orderLineNumber());
      if (orderLine.isEmpty()) {
        discrepancies.add(
            new Discrepancy(
                line.lineNumber(),
                DiscrepancyKind.ORDER_LINE_NOT_FOUND,
                null,
                null,
                null,
                "Order %s has no line %d".formatted(po.orderNumber(), line.orderLineNumber())));
        continue;
      }
      List<Discrepancy> lineDiscrepancies =
          checkLine(line, orderLine.get(), po.orderNumber(), quantityByOrderLine);
      discrepancies.addAll(lineDiscrepancies);
      if (lineDiscrepancies.isEmpty()) {
        matched.add(
            new MatchOutcome.MatchedLine(
                line.lineNumber(), po.orderNumber(), line.orderLineNumber()));
      }
    }

    Optional<PurchaseOrder> firstOrder =
        orders.values().stream().flatMap(Optional::stream).findFirst();
    return new MatchOutcome(
        discrepancies,
        matched,
        firstOrder.map(PurchaseOrder::supplierCode).orElse(null),
        firstOrder.map(PurchaseOrder::buyerCode).orElse(null));
  }

  private List<Discrepancy> checkLine(
      SupplierInvoice.Line line,
      OrderLine orderLine,
      String orderNumber,
      Map<String, BigDecimal> quantityByOrderLine) {
    List<Discrepancy> found = new ArrayList<>(2);
    if (orderLine.netPrice().signum() > 0) {
      Percentage variance = Percentage.variance(line.unitNetPrice(), orderLine.netPrice());
      if (variance.isGreaterThan(policy.priceTolerance())) {
        found.add(
            new Discrepancy(
                line.lineNumber(),
                DiscrepancyKind.PRICE_ABOVE_TOLERANCE,
                orderLine.netPrice(),
                line.unitNetPrice(),
                variance.value(),
                "Line %d: price %s is %s above the order price %s (tolerance %s)"
                    .formatted(
                        line.lineNumber(),
                        line.unitNetPrice().toPlainString(),
                        variance,
                        orderLine.netPrice().toPlainString(),
                        policy.priceTolerance())));
      }
    }
    BigDecimal invoicedSoFar =
        quantityByOrderLine.merge(
            orderNumber + "/" + orderLine.lineNumber(), line.quantity(), BigDecimal::add);
    if (invoicedSoFar.compareTo(orderLine.invoiceableQuantity()) > 0) {
      found.add(
          new Discrepancy(
              line.lineNumber(),
              DiscrepancyKind.QUANTITY_ABOVE_RECEIVED,
              orderLine.invoiceableQuantity(),
              invoicedSoFar,
              null,
              "Line %d: %s invoiced for order line %s/%d, only %s received and not yet invoiced"
                  .formatted(
                      line.lineNumber(),
                      invoicedSoFar.toPlainString(),
                      orderNumber,
                      orderLine.lineNumber(),
                      orderLine.invoiceableQuantity().toPlainString())));
    }
    return found;
  }
}
