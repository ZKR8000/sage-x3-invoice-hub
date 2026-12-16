package io.github.zkr8000.invoicehub.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import io.github.zkr8000.invoicehub.contracts.EventEnvelope;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.json.JsonMapper;

class OutboxWriterTest {

  private static final Instant NOW = Instant.parse("2026-12-16T10:00:00Z");

  private final OutboxRepository repository = mock(OutboxRepository.class);
  private final EventSerializer serializer = new EventSerializer(JsonMapper.builder().build());
  private final OutboxWriter writer =
      new OutboxWriter(repository, serializer, Clock.fixed(NOW, ZoneOffset.UTC));

  @Test
  void storesTheEventKeyedByInvoiceSoThatItsEventsStayInOrder() {
    UUID invoiceId = UUID.randomUUID();
    var envelope =
        EventEnvelope.create("invoice.test", invoiceId, "corr-1", NOW, new TestPayload("FA-1"));

    writer.append("invoice.test.v1", envelope);

    var stored = ArgumentCaptor.forClass(OutboxMessage.class);
    verify(repository).save(stored.capture());
    OutboxMessage message = stored.getValue();
    assertThat(message.getId()).isEqualTo(envelope.eventId());
    assertThat(message.getTopic()).isEqualTo("invoice.test.v1");
    assertThat(message.getMessageKey()).isEqualTo(invoiceId.toString());
    assertThat(message.getEventType()).isEqualTo("invoice.test");
    assertThat(serializer.read(message.getPayload(), TestPayload.class)).isEqualTo(envelope);
  }

  record TestPayload(String invoiceNumber) {}
}
