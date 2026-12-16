package io.github.zkr8000.invoicehub.x3connector.adapter.out.messaging;

import io.github.zkr8000.invoicehub.contracts.EventEnvelope;
import io.github.zkr8000.invoicehub.contracts.InvoicePostedV1;
import io.github.zkr8000.invoicehub.contracts.InvoicePostingFailedV1;
import io.github.zkr8000.invoicehub.contracts.Topics;
import io.github.zkr8000.invoicehub.messaging.CorrelationId;
import io.github.zkr8000.invoicehub.messaging.OutboxWriter;
import io.github.zkr8000.invoicehub.x3connector.application.port.out.PostingEventPublisher;
import io.github.zkr8000.invoicehub.x3connector.domain.Posting;
import java.time.Clock;

public class OutboxPostingEventPublisher implements PostingEventPublisher {

  private final OutboxWriter outbox;
  private final Clock clock;

  public OutboxPostingEventPublisher(OutboxWriter outbox, Clock clock) {
    this.outbox = outbox;
    this.clock = clock;
  }

  @Override
  public void posted(Posting posting) {
    outbox.append(
        Topics.INVOICE_POSTED,
        EventEnvelope.create(
            InvoicePostedV1.TYPE,
            posting.invoiceId(),
            CorrelationId.currentOrNew(),
            clock.instant(),
            new InvoicePostedV1(
                posting.supplierSiren(),
                posting.supplierInvoiceNumber(),
                posting.x3DocumentNumber(),
                posting.recordedAt())));
  }

  @Override
  public void rejected(Posting posting) {
    outbox.append(
        Topics.INVOICE_POSTING_FAILED,
        EventEnvelope.create(
            InvoicePostingFailedV1.TYPE,
            posting.invoiceId(),
            CorrelationId.currentOrNew(),
            clock.instant(),
            new InvoicePostingFailedV1(
                posting.supplierSiren(),
                posting.supplierInvoiceNumber(),
                posting.buyerCode(),
                posting.rejectionReason(),
                posting.x3Message())));
  }
}
