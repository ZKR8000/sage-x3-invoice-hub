package io.github.zkr8000.invoicehub.intake;

import io.github.zkr8000.invoicehub.intake.domain.InvoiceContent;
import io.github.zkr8000.invoicehub.intake.domain.InvoiceLine;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Test data shared by the intake tests. Fictitious companies and SIRENs. */
public final class InvoiceFixtures {

  public static final String SUPPLIER_SIREN = "123456782";
  public static final String BUYER_SIREN = "987654324";

  private InvoiceFixtures() {}

  /** The content of {@code invoices/valid-invoice.xml}. */
  public static InvoiceContent validContent() {
    return new InvoiceContent(
        SUPPLIER_SIREN,
        "Cartonnages du Centre SA",
        BUYER_SIREN,
        "FA-2026-0042",
        LocalDate.of(2026, 11, 20),
        LocalDate.of(2026, 12, 20),
        "EUR",
        new BigDecimal("195.00"),
        new BigDecimal("39.00"),
        new BigDecimal("234.00"),
        List.of(
            line(1, "EMB-0001", "100", "1.25", "125.00", "20", 1000),
            line(2, "ETQ-0003", "2000", "0.035", "70.00", "20", 2000)));
  }

  public static InvoiceLine line(
      int number,
      String item,
      String quantity,
      String price,
      String amount,
      String vatRate,
      Integer orderLine) {
    return new InvoiceLine(
        number,
        item,
        "Item " + item,
        new BigDecimal(quantity),
        new BigDecimal(price),
        new BigDecimal(amount),
        new BigDecimal(vatRate),
        "CF26000123",
        orderLine);
  }

  public static byte[] resource(String path) {
    try (InputStream in = InvoiceFixtures.class.getClassLoader().getResourceAsStream(path)) {
      if (in == null) {
        throw new IllegalArgumentException("No test resource " + path);
      }
      return in.readAllBytes();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
