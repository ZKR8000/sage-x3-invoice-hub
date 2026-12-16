package io.github.zkr8000.invoicehub.intake.adapter.out.messaging;

import io.github.zkr8000.invoicehub.contracts.EventEnvelope;
import io.github.zkr8000.invoicehub.contracts.InvoiceReceivedV1;
import io.github.zkr8000.invoicehub.contracts.InvoiceSnapshot;
import io.github.zkr8000.invoicehub.contracts.Topics;
import io.github.zkr8000.invoicehub.intake.application.port.out.InvoiceEventPublisher;
import io.github.zkr8000.invoicehub.intake.domain.Invoice;
import io.github.zkr8000.invoicehub.intake.domain.InvoiceContent;
import io.github.zkr8000.invoicehub.messaging.CorrelationId;
import io.github.zkr8000.invoicehub.messaging.OutboxWriter;
import java.time.Clock;

/** Writes {@code invoice.received.v1} to the outbox; the relay publishes it after the commit. */
public class OutboxInvoiceEventPublisher implements InvoiceEventPublisher {

  private final OutboxWriter outbox;
  private final Clock clock;

  public OutboxInvoiceEventPublisher(OutboxWriter outbox, Clock clock) {
    this.outbox = outbox;
    this.clock = clock;
  }

  @Override
  public void invoiceReceived(Invoice invoice) {
    outbox.append(
        Topics.INVOICE_RECEIVED,
        EventEnvelope.create(
            InvoiceReceivedV1.TYPE,
            invoice.id().value(),
            CorrelationId.currentOrNew(),
            clock.instant(),
            new InvoiceReceivedV1(snapshot(invoice.content()))));
  }

  static InvoiceSnapshot snapshot(InvoiceContent c) {
    return new InvoiceSnapshot(
        c.supplierSiren(),
        c.supplierName(),
        c.buyerSiren(),
        c.invoiceNumber(),
        c.issueDate(),
        c.dueDate(),
        c.currency(),
        c.totalExclVat(),
        c.totalVat(),
        c.totalInclVat(),
        c.lines().stream()
            .map(l ->
                new InvoiceSnapshot.Line(
                    l.lineNumber(),
                    l.itemCode(),
                    l.description(),
                    l.quantity(),
                    l.unitNetPrice(),
                    l.lineNetAmount(),
                    l.vatRate(),
                    l.orderNumber(),
                    l.orderLineNumber()))
            .toList());
  }
}
