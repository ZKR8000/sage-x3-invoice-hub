package io.github.zkr8000.invoicehub.matching.domain;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.zkr8000.invoicehub.kernel.Percentage;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class ThreeWayMatcherTest {

  private static final String SUPPLIER = "123456782";

  private static final PurchaseOrder ORDER =
      new PurchaseOrder(
          "CF26000123",
          SUPPLIER,
          "F0001",
          "ACH01",
          List.of(
              new OrderLine(1000, "EMB-0001", dec("1.25"), dec("100"), dec("100"), dec("0")),
              new OrderLine(2000, "ETQ-0003", dec("0.035"), dec("2000"), dec("1500"), dec("500"))));

  private final ThreeWayMatcher matcher =
      new ThreeWayMatcher(new MatchingPolicy(Percentage.of("2")));

  @Test
  void matchesWhenPricesAndQuantitiesAgree() {
    var outcome =
        matcher.match(
            invoice(line(1, "100", "1.25", 1000), line(2, "1000", "0.035", 2000)),
            ThreeWayMatcherTest::order);

    assertThat(outcome.isMatched()).isTrue();
    assertThat(outcome.matchedLines()).hasSize(2);
    assertThat(outcome.supplierCode()).isEqualTo("F0001");
    assertThat(outcome.buyerCode()).isEqualTo("ACH01");
  }

  @Test
  void acceptsAPriceIncreaseUpToTheToleranceAndAnyDecrease() {
    // 1.275 is exactly +2.00 %
    assertThat(
            matcher
                .match(invoice(line(1, "100", "1.275", 1000)), ThreeWayMatcherTest::order)
                .isMatched())
        .isTrue();
    assertThat(
            matcher
                .match(invoice(line(1, "100", "1.10", 1000)), ThreeWayMatcherTest::order)
                .isMatched())
        .isTrue();
  }

  @Test
  void disputesAPriceAboveTheTolerance() {
    var outcome = matcher.match(invoice(line(1, "100", "1.29", 1000)), ThreeWayMatcherTest::order);

    assertThat(outcome.discrepancies())
        .singleElement()
        .satisfies(d -> {
          assertThat(d.kind()).isEqualTo(DiscrepancyKind.PRICE_ABOVE_TOLERANCE);
          assertThat(d.lineNumber()).isEqualTo(1);
          assertThat(d.expected()).isEqualByComparingTo("1.25");
          assertThat(d.actual()).isEqualByComparingTo("1.29");
          assertThat(d.variancePercent()).isEqualByComparingTo("3.20");
        });
    assertThat(outcome.matchedLines()).isEmpty();
  }

  @Test
  void disputesAQuantityAboveWhatWasReceivedAndNotYetInvoiced() {
    // line 2000: received 1500, already invoiced 500 -> 1000 left
    var outcome =
        matcher.match(invoice(line(1, "1001", "0.035", 2000)), ThreeWayMatcherTest::order);

    assertThat(outcome.discrepancies())
        .extracting(Discrepancy::kind)
        .containsExactly(DiscrepancyKind.QUANTITY_ABOVE_RECEIVED);
    assertThat(outcome.discrepancies().getFirst().expected()).isEqualByComparingTo("1000");
  }

  @Test
  void addsUpTwoInvoiceLinesChargingTheSameOrderLine() {
    var outcome =
        matcher.match(
            invoice(line(1, "600", "0.035", 2000), line(2, "600", "0.035", 2000)),
            ThreeWayMatcherTest::order);

    assertThat(outcome.discrepancies())
        .singleElement()
        .satisfies(d -> {
          assertThat(d.lineNumber()).isEqualTo(2);
          assertThat(d.actual()).isEqualByComparingTo("1200");
        });
  }

  @Test
  void disputesAnInvoiceFromAnotherSupplierOnce() {
    var invoice =
        new SupplierInvoice(
            UUID.randomUUID(),
            "111111118",
            "X-1",
            List.of(line(1, "10", "1.25", 1000), line(2, "10", "0.035", 2000)));

    var outcome = matcher.match(invoice, ThreeWayMatcherTest::order);

    assertThat(outcome.discrepancies())
        .extracting(Discrepancy::kind)
        .containsExactly(DiscrepancyKind.SUPPLIER_MISMATCH);
  }

  @Test
  void reportsMissingReferencesOrdersAndLines() {
    var invoice =
        invoice(
            new SupplierInvoice.Line(1, dec("1"), dec("1"), null, null),
            new SupplierInvoice.Line(2, dec("1"), dec("1"), "CF99999999", 1000),
            line(3, "1", "1.25", 9000));

    var outcome = matcher.match(invoice, ThreeWayMatcherTest::order);

    assertThat(outcome.discrepancies())
        .extracting(Discrepancy::kind)
        .containsExactly(
            DiscrepancyKind.NO_ORDER_REFERENCE,
            DiscrepancyKind.ORDER_NOT_FOUND,
            DiscrepancyKind.ORDER_LINE_NOT_FOUND);
  }

  @Test
  void looksUpEachOrderOnce() {
    var calls = new AtomicInteger();
    matcher.match(
        invoice(line(1, "1", "1.25", 1000), line(2, "1", "0.035", 2000)),
        number -> {
          calls.incrementAndGet();
          return order(number);
        });

    assertThat(calls).hasValue(1);
  }

  private static Optional<PurchaseOrder> order(String number) {
    return Optional.ofNullable(Map.of(ORDER.orderNumber(), ORDER).get(number));
  }

  private static SupplierInvoice invoice(SupplierInvoice.Line... lines) {
    return new SupplierInvoice(UUID.randomUUID(), SUPPLIER, "FA-1", List.of(lines));
  }

  private static SupplierInvoice.Line line(
      int number, String quantity, String price, int orderLine) {
    return new SupplierInvoice.Line(number, dec(quantity), dec(price), "CF26000123", orderLine);
  }

  private static BigDecimal dec(String value) {
    return new BigDecimal(value);
  }
}
