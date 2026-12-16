package io.github.zkr8000.invoicehub.matching.adapter.out.messaging;

import io.github.zkr8000.invoicehub.contracts.EventEnvelope;
import io.github.zkr8000.invoicehub.contracts.InvoiceDisputedV1;
import io.github.zkr8000.invoicehub.contracts.InvoiceMatchedV1;
import io.github.zkr8000.invoicehub.contracts.InvoiceSnapshot;
import io.github.zkr8000.invoicehub.contracts.Topics;
import io.github.zkr8000.invoicehub.matching.application.port.out.MatchEventPublisher;
import io.github.zkr8000.invoicehub.matching.domain.InvoiceMatch;
import io.github.zkr8000.invoicehub.matching.domain.MatchStatus;
import io.github.zkr8000.invoicehub.messaging.CorrelationId;
import io.github.zkr8000.invoicehub.messaging.OutboxWriter;
import java.time.Clock;

public class OutboxMatchEventPublisher implements MatchEventPublisher {

  private final OutboxWriter outbox;
  private final Clock clock;

  public OutboxMatchEventPublisher(OutboxWriter outbox, Clock clock) {
    this.outbox = outbox;
    this.clock = clock;
  }

  @Override
  public void matched(InvoiceMatch match, InvoiceSnapshot invoice) {
    var payload =
        new InvoiceMatchedV1(
            invoice,
            match.supplierCode(),
            match.buyerCode(),
            match.matchedLines().stream()
                .map(l ->
                    new InvoiceMatchedV1.MatchedLine(
                        l.invoiceLineNumber(), l.orderNumber(), l.orderLineNumber()))
                .toList(),
            match.status() == MatchStatus.ACCEPTED_BY_BUYER);
    outbox.append(
        Topics.INVOICE_MATCHED,
        EventEnvelope.create(
            InvoiceMatchedV1.TYPE,
            match.invoiceId(),
            CorrelationId.currentOrNew(),
            clock.instant(),
            payload));
  }

  @Override
  public void disputed(InvoiceMatch match) {
    var payload =
        new InvoiceDisputedV1(
            match.supplierSiren(),
            match.invoiceNumber(),
            match.buyerCode(),
            match.discrepancies().stream()
                .map(d ->
                    new InvoiceDisputedV1.Discrepancy(
                        d.lineNumber(),
                        InvoiceDisputedV1.DiscrepancyKind.valueOf(d.kind().name()),
                        d.expected(),
                        d.actual(),
                        d.variancePercent(),
                        d.message()))
                .toList());
    outbox.append(
        Topics.INVOICE_DISPUTED,
        EventEnvelope.create(
            InvoiceDisputedV1.TYPE,
            match.invoiceId(),
            CorrelationId.currentOrNew(),
            clock.instant(),
            payload));
  }
}
