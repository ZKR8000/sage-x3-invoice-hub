package io.github.zkr8000.invoicehub.x3connector.adapter.in.messaging;

import io.github.zkr8000.invoicehub.contracts.EventEnvelope;
import io.github.zkr8000.invoicehub.contracts.InvoiceMatchedV1;
import io.github.zkr8000.invoicehub.contracts.Topics;
import io.github.zkr8000.invoicehub.messaging.CorrelationId;
import io.github.zkr8000.invoicehub.messaging.EventSerializer;
import io.github.zkr8000.invoicehub.messaging.IdempotentConsumer;
import io.github.zkr8000.invoicehub.x3connector.application.port.in.PostInvoiceUseCase;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Posts every matched invoice. When Sage X3 is down the exception rolls the transaction back and
 * the error handler redelivers the record later, then parks it on the dead-letter topic.
 */
@Component
class PostingEventListener {

  static final String CONSUMER = "x3-connector";

  private final PostInvoiceUseCase postInvoice;
  private final IdempotentConsumer idempotency;
  private final EventSerializer serializer;

  PostingEventListener(
      PostInvoiceUseCase postInvoice, IdempotentConsumer idempotency, EventSerializer serializer) {
    this.postInvoice = postInvoice;
    this.idempotency = idempotency;
    this.serializer = serializer;
  }

  @KafkaListener(topics = Topics.INVOICE_MATCHED, groupId = CONSUMER)
  @Transactional
  void onInvoiceMatched(ConsumerRecord<String, String> record) {
    EventEnvelope<InvoiceMatchedV1> event = serializer.read(record.value(), InvoiceMatchedV1.class);
    CorrelationId.set(event.correlationId());
    try {
      if (idempotency.firstDelivery(event.eventId(), CONSUMER)) {
        postInvoice.post(event.invoiceId(), event.payload());
      }
    } finally {
      CorrelationId.clear();
    }
  }
}
