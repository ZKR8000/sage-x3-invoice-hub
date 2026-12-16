package io.github.zkr8000.invoicehub.matching;

import io.github.zkr8000.invoicehub.contracts.InvoiceSnapshot;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

/** Fictitious invoice and purchase order shared by the matching tests. */
public final class MatchingFixtures {

  public static final String ORDER_NUMBER = "CF26000123";

  private MatchingFixtures() {}

  /** The invoice of the intake fixture: two lines at the order prices. */
  public static InvoiceSnapshot invoice(String priceOfFirstLine) {
    BigDecimal price = new BigDecimal(priceOfFirstLine);
    BigDecimal first = price.multiply(new BigDecimal("100")).setScale(2);
    BigDecimal exclVat = first.add(new BigDecimal("70.00"));
    BigDecimal vat = exclVat.multiply(new BigDecimal("0.20")).setScale(2);
    return new InvoiceSnapshot(
        "123456782",
        "Cartonnages du Centre SA",
        "987654324",
        "FA-2026-0042",
        LocalDate.of(2026, 11, 20),
        LocalDate.of(2026, 12, 20),
        "EUR",
        exclVat,
        vat,
        exclVat.add(vat),
        List.of(
            new InvoiceSnapshot.Line(
                1,
                "EMB-0001",
                "Carton",
                new BigDecimal("100"),
                price,
                first,
                new BigDecimal("20"),
                ORDER_NUMBER,
                1000),
            new InvoiceSnapshot.Line(
                2,
                "ETQ-0003",
                "Étiquette",
                new BigDecimal("2000"),
                new BigDecimal("0.035"),
                new BigDecimal("70.00"),
                new BigDecimal("20"),
                ORDER_NUMBER,
                2000)));
  }

  /** The purchase order example published by x3-connector's API contract. */
  public static String purchaseOrderJson() {
    try (InputStream in =
        MatchingFixtures.class
            .getClassLoader()
            .getResourceAsStream("contracts/http/purchase-order-CF26000123.json")) {
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
