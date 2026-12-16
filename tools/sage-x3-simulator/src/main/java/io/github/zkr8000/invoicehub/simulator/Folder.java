package io.github.zkr8000.invoicehub.simulator;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Component;

/**
 * In-memory content of the simulated folder, seeded with fictitious suppliers and orders. Changes
 * made by posted invoices are lost on restart, which is what a demo needs.
 */
@Component
class Folder {

  static final Set<String> TAX_CODES = Set.of("NOR", "INT", "RED", "SRD", "EXO");
  private static final DateTimeFormatter PERIOD = DateTimeFormatter.ofPattern("yyMM");

  record Supplier(String code, String name, String siren, String country) {}

  static final class OrderLine {
    final int number;
    final String itemCode;
    final BigDecimal netPrice;
    final BigDecimal ordered;
    final BigDecimal received;
    BigDecimal invoiced;

    OrderLine(
        int number,
        String itemCode,
        String netPrice,
        String ordered,
        String received,
        String invoiced) {
      this.number = number;
      this.itemCode = itemCode;
      this.netPrice = new BigDecimal(netPrice);
      this.ordered = new BigDecimal(ordered);
      this.received = new BigDecimal(received);
      this.invoiced = new BigDecimal(invoiced);
    }
  }

  record Order(
      String number,
      String site,
      String supplierCode,
      String buyerCode,
      String currency,
      LocalDate orderDate,
      List<OrderLine> lines) {

    Optional<OrderLine> line(int number) {
      return lines.stream().filter(l -> l.number == number).findFirst();
    }
  }

  record Invoice(String number, String supplierCode, String supplierReference) {}

  private final Map<String, Supplier> suppliers = new LinkedHashMap<>();
  private final Map<String, Order> orders = new LinkedHashMap<>();
  private final List<Invoice> invoices = new ArrayList<>();
  private final AtomicInteger sequence = new AtomicInteger();

  Folder() {
    reset();
  }

  /** Puts the seed data back, as after a restart. */
  synchronized void reset() {
    suppliers.clear();
    orders.clear();
    invoices.clear();
    sequence.set(0);
    suppliers.put("F0001", new Supplier("F0001", "Cartonnages du Centre SA", "123456782", "FR"));
    suppliers.put("F0002", new Supplier("F0002", "Imprimerie Démo SARL", "111111118", "FR"));
    orders.put(
        "CF26000123",
        new Order(
            "CF26000123",
            "SITE1",
            "F0001",
            "ACH01",
            "EUR",
            LocalDate.of(2026, 11, 2),
            List.of(
                new OrderLine(1000, "EMB-0001", "1.25", "100", "100", "0"),
                new OrderLine(2000, "ETQ-0003", "0.035", "2000", "2000", "0"))));
    orders.put(
        "CF26000124",
        new Order(
            "CF26000124",
            "SITE1",
            "F0002",
            "ACH02",
            "EUR",
            LocalDate.of(2026, 11, 9),
            List.of(new OrderLine(1000, "FLM-0010", "12.40", "50", "30", "0"))));
  }

  synchronized Optional<Supplier> supplier(String code) {
    return Optional.ofNullable(suppliers.get(code));
  }

  synchronized Optional<Order> order(String number) {
    return Optional.ofNullable(orders.get(number));
  }

  synchronized Optional<Invoice> invoice(String supplierCode, String supplierReference) {
    return invoices.stream()
        .filter(i ->
            i.supplierCode().equals(supplierCode)
                && i.supplierReference().equals(supplierReference))
        .findFirst();
  }

  /** Records a checked invoice: the invoiced quantities of the order lines go up. */
  synchronized Invoice add(
      String supplierCode, String supplierReference, LocalDate date, List<InvoicedLine> lines) {
    for (InvoicedLine l : lines) {
      OrderLine line = orders.get(l.orderNumber()).line(l.orderLine()).orElseThrow();
      line.invoiced = line.invoiced.add(l.quantity());
    }
    var invoice =
        new Invoice(
            "FAF%s-%06d".formatted(date.format(PERIOD), sequence.incrementAndGet()),
            supplierCode,
            supplierReference);
    invoices.add(invoice);
    return invoice;
  }

  record InvoicedLine(String orderNumber, int orderLine, BigDecimal quantity) {}
}
