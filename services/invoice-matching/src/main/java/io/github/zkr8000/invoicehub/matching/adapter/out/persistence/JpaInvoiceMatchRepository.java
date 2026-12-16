package io.github.zkr8000.invoicehub.matching.adapter.out.persistence;

import io.github.zkr8000.invoicehub.contracts.InvoiceSnapshot;
import io.github.zkr8000.invoicehub.matching.application.port.out.InvoiceMatchRepository;
import io.github.zkr8000.invoicehub.matching.domain.Discrepancy;
import io.github.zkr8000.invoicehub.matching.domain.InvoiceMatch;
import io.github.zkr8000.invoicehub.matching.domain.MatchOutcome;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

@Repository
public class JpaInvoiceMatchRepository implements InvoiceMatchRepository {

  private final SpringDataInvoiceMatchRepository jpa;
  private final JsonMapper json;

  JpaInvoiceMatchRepository(SpringDataInvoiceMatchRepository jpa, JsonMapper json) {
    this.jpa = jpa;
    this.json = json;
  }

  @Override
  public void add(InvoiceMatch match, InvoiceSnapshot invoice) {
    var entity = new InvoiceMatchJpaEntity();
    entity.invoiceId = match.invoiceId();
    entity.invoiceDocument = json.writeValueAsString(invoice);
    copy(match, entity);
    jpa.save(entity);
  }

  @Override
  public void update(InvoiceMatch match) {
    var entity =
        jpa.findById(match.invoiceId())
            .orElseThrow(() -> new IllegalStateException("No match " + match.invoiceId()));
    copy(match, entity);
  }

  @Override
  public Optional<InvoiceMatch> find(UUID invoiceId) {
    return jpa.findById(invoiceId).map(JpaInvoiceMatchRepository::toDomain);
  }

  @Override
  public Optional<InvoiceSnapshot> findInvoice(UUID invoiceId) {
    return jpa.findById(invoiceId)
        .map(e -> json.readValue(e.invoiceDocument, InvoiceSnapshot.class));
  }

  private static void copy(InvoiceMatch m, InvoiceMatchJpaEntity e) {
    e.supplierSiren = m.supplierSiren();
    e.invoiceNumber = m.invoiceNumber();
    e.supplierCode = m.supplierCode();
    e.buyerCode = m.buyerCode();
    e.status = m.status();
    e.matchedAt = m.matchedAt();
    e.decidedBy = m.decidedBy();
    e.decisionComment = m.decisionComment();
    e.decidedAt = m.decidedAt();
    e.x3DocumentNumber = m.x3DocumentNumber();
    e.discrepancies.clear();
    for (Discrepancy d : m.discrepancies()) {
      var row = new DiscrepancyEmbeddable();
      row.lineNumber = d.lineNumber();
      row.kind = d.kind();
      row.expected = d.expected();
      row.actual = d.actual();
      row.variancePercent = d.variancePercent();
      row.message = d.message();
      e.discrepancies.add(row);
    }
    e.matchedLines.clear();
    for (MatchOutcome.MatchedLine l : m.matchedLines()) {
      var row = new MatchedLineEmbeddable();
      row.invoiceLineNumber = l.invoiceLineNumber();
      row.orderNumber = l.orderNumber();
      row.orderLineNumber = l.orderLineNumber();
      e.matchedLines.add(row);
    }
  }

  private static InvoiceMatch toDomain(InvoiceMatchJpaEntity e) {
    return InvoiceMatch.restore(
        e.invoiceId,
        e.supplierSiren,
        e.invoiceNumber,
        e.supplierCode,
        e.buyerCode,
        e.discrepancies.stream()
            .map(d ->
                new Discrepancy(
                    d.lineNumber, d.kind, d.expected, d.actual, d.variancePercent, d.message))
            .toList(),
        e.matchedLines.stream()
            .map(l ->
                new MatchOutcome.MatchedLine(l.invoiceLineNumber, l.orderNumber, l.orderLineNumber))
            .toList(),
        e.matchedAt,
        e.status,
        e.decidedBy,
        e.decisionComment,
        e.decidedAt,
        e.x3DocumentNumber);
  }
}
