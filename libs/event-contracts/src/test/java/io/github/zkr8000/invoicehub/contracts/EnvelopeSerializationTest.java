package io.github.zkr8000.invoicehub.contracts;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

class EnvelopeSerializationTest {

  private final JsonMapper mapper = JsonMapper.builder().build();

  @Test
  void anEnvelopeSurvivesARoundTripThroughJson() {
    var line =
        new InvoiceSnapshot.Line(
            1,
            "EMB-0001",
            "Carton double cannelure",
            new BigDecimal("100"),
            new BigDecimal("1.25"),
            new BigDecimal("125.00"),
            new BigDecimal("20"),
            "CF26000123",
            1000);
    var invoice =
        new InvoiceSnapshot(
            "123456782",
            "Cartonnages du Centre SA",
            "987654324",
            "FA-2026-0042",
            LocalDate.of(2026, 11, 20),
            LocalDate.of(2026, 12, 20),
            "EUR",
            new BigDecimal("125.00"),
            new BigDecimal("25.00"),
            new BigDecimal("150.00"),
            List.of(line));
    var envelope =
        EventEnvelope.create(
            InvoiceReceivedV1.TYPE,
            UUID.randomUUID(),
            "corr-1",
            Instant.parse("2026-12-16T09:00:00Z"),
            new InvoiceReceivedV1(invoice));

    String json = mapper.writeValueAsString(envelope);
    EventEnvelope<InvoiceReceivedV1> read = mapper.readValue(json, new TypeReference<>() {});

    assertThat(read).isEqualTo(envelope);
  }
}
