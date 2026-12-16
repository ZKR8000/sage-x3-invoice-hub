package io.github.zkr8000.invoicehub.matching.adapter.in.messaging;

import io.github.zkr8000.invoicehub.contracts.EventEnvelope;
import io.github.zkr8000.invoicehub.contracts.InvoicePostedV1;
import io.github.zkr8000.invoicehub.contracts.InvoiceReceivedV1;
import io.github.zkr8000.invoicehub.contracts.Topics;
import io.github.zkr8000.invoicehub.matching.application.port.in.MatchInvoiceUseCase;
import io.github.zkr8000.invoicehub.matching.application.port.in.RecordPostingUseCase;
import io.github.zkr8000.invoicehub.messaging.CorrelationId;
import io.github.zkr8000.invoicehub.messaging.EventSerializer;
import io.github.zkr8000.invoicehub.messaging.IdempotentConsumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consumes the events matching reacts to. Each event is applied once: the idempotency mark and the
 * change are committed together.
 */
@Component
class MatchingEventListener {

  static final String CONSUMER = "invoice-matching";

  private final MatchInvoiceUseCase matchInvoice;
  private final RecordPostingUseCase recordPosting;
  private final IdempotentConsumer idempotency;
  private final EventSerializer serializer;

  MatchingEventListener(
      MatchInvoiceUseCase matchInvoice,
      RecordPostingUseCase recordPosting,
      IdempotentConsumer idempotency,
      EventSerializer serializer) {
    this.matchInvoice = matchInvoice;
    this.recordPosting = recordPosting;
    this.idempotency = idempotency;
    this.serializer = serializer;
  }

  @KafkaListener(topics = Topics.INVOICE_RECEIVED, groupId = CONSUMER)
  @Transactional
  void onInvoiceReceived(ConsumerRecord<String, String> record) {
    EventEnvelope<InvoiceReceivedV1> event =
        serializer.read(record.value(), InvoiceReceivedV1.class);
    handle(event, () -> matchInvoice.match(event.invoiceId(), event.payload().invoice()));
  }

  @KafkaListener(topics = Topics.INVOICE_POSTED, groupId = CONSUMER)
  @Transactional
  void onInvoicePosted(ConsumerRecord<String, String> record) {
    EventEnvelope<InvoicePostedV1> event = serializer.read(record.value(), InvoicePostedV1.class);
    handle(
        event, () -> recordPosting.posted(event.invoiceId(), event.payload().x3DocumentNumber()));
  }

  private void handle(EventEnvelope<?> event, Runnable action) {
    CorrelationId.set(event.correlationId());
    try {
      if (idempotency.firstDelivery(event.eventId(), CONSUMER)) {
        action.run();
      }
    } finally {
      CorrelationId.clear();
    }
  }
}
