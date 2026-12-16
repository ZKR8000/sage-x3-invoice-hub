package io.github.zkr8000.invoicehub.matching.adapter.in.web;

import io.github.zkr8000.invoicehub.matching.domain.Discrepancy;
import io.github.zkr8000.invoicehub.matching.domain.InvoiceMatch;
import io.github.zkr8000.invoicehub.matching.domain.MatchStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record MatchResponse(
    UUID invoiceId,
    String supplierSiren,
    String invoiceNumber,
    String supplierCode,
    String buyerCode,
    MatchStatus status,
    List<Discrepancy> discrepancies,
    Instant matchedAt,
    String decidedBy,
    String decisionComment,
    Instant decidedAt,
    String x3DocumentNumber) {

  static MatchResponse from(InvoiceMatch m) {
    return new MatchResponse(
        m.invoiceId(),
        m.supplierSiren(),
        m.invoiceNumber(),
        m.supplierCode(),
        m.buyerCode(),
        m.status(),
        m.discrepancies(),
        m.matchedAt(),
        m.decidedBy(),
        m.decisionComment(),
        m.decidedAt(),
        m.x3DocumentNumber());
  }
}
