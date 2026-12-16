package io.github.zkr8000.invoicehub.x3connector;

import io.github.zkr8000.invoicehub.contracts.InvoiceMatchedV1;
import io.github.zkr8000.invoicehub.contracts.InvoiceSnapshot;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

/** Fictitious data shared by the connector tests. */
public final class X3ConnectorFixtures {

  private X3ConnectorFixtures() {}

  public static InvoiceMatchedV1 matched(String vatRate) {
    var invoice =
        new InvoiceSnapshot(
            "123456782",
            "Cartonnages du Centre SA",
            "987654324",
            "FA-2026-0042",
            LocalDate.of(2026, 11, 20),
            LocalDate.of(2026, 12, 20),
            "EUR",
            new BigDecimal("195.00"),
            new BigDecimal("39.00"),
            new BigDecimal("234.00"),
            List.of(
                new InvoiceSnapshot.Line(
                    1,
                    "EMB-0001",
                    "Carton",
                    new BigDecimal("100"),
                    new BigDecimal("1.25"),
                    new BigDecimal("125.00"),
                    new BigDecimal(vatRate),
                    "CF26000123",
                    1000),
                new InvoiceSnapshot.Line(
                    2,
                    "ETQ-0003",
                    "Étiquette",
                    new BigDecimal("2000"),
                    new BigDecimal("0.035"),
                    new BigDecimal("70.00"),
                    new BigDecimal("20"),
                    "CF26000123",
                    2000)));
    return new InvoiceMatchedV1(
        invoice,
        "F0001",
        "ACH01",
        List.of(
            new InvoiceMatchedV1.MatchedLine(1, "CF26000123", 1000),
            new InvoiceMatchedV1.MatchedLine(2, "CF26000123", 2000)),
        false);
  }

  public static String resource(String path) {
    try (InputStream in = X3ConnectorFixtures.class.getClassLoader().getResourceAsStream(path)) {
      if (in == null) {
        throw new IllegalArgumentException("No test resource " + path);
      }
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
