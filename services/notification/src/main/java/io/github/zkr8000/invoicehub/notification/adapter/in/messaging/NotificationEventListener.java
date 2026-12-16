package io.github.zkr8000.invoicehub.notification.adapter.in.messaging;

import io.github.zkr8000.invoicehub.contracts.EventEnvelope;
import io.github.zkr8000.invoicehub.contracts.InvoiceDisputedV1;
import io.github.zkr8000.invoicehub.contracts.InvoicePostingFailedV1;
import io.github.zkr8000.invoicehub.contracts.Topics;
import io.github.zkr8000.invoicehub.messaging.CorrelationId;
import io.github.zkr8000.invoicehub.messaging.EventSerializer;
import io.github.zkr8000.invoicehub.messaging.IdempotentConsumer;
import io.github.zkr8000.invoicehub.notification.application.port.in.NotifyUseCase;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Queues one notification per event; sending happens later, out of the Kafka consumer. */
@Component
class NotificationEventListener {

  static final String CONSUMER = "notification";

  private final NotifyUseCase notify;
  private final IdempotentConsumer idempotency;
  private final EventSerializer serializer;

  NotificationEventListener(
      NotifyUseCase notify, IdempotentConsumer idempotency, EventSerializer serializer) {
    this.notify = notify;
    this.idempotency = idempotency;
    this.serializer = serializer;
  }

  @KafkaListener(topics = Topics.INVOICE_DISPUTED, groupId = CONSUMER)
  @Transactional
  void onInvoiceDisputed(ConsumerRecord<String, String> record) {
    EventEnvelope<InvoiceDisputedV1> event =
        serializer.read(record.value(), InvoiceDisputedV1.class);
    handle(event, () -> notify.disputed(event.invoiceId(), event.payload()));
  }

  @KafkaListener(topics = Topics.INVOICE_POSTING_FAILED, groupId = CONSUMER)
  @Transactional
  void onPostingFailed(ConsumerRecord<String, String> record) {
    EventEnvelope<InvoicePostingFailedV1> event =
        serializer.read(record.value(), InvoicePostingFailedV1.class);
    handle(event, () -> notify.postingFailed(event.invoiceId(), event.payload()));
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
