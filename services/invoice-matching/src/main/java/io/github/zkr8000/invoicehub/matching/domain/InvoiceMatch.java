package io.github.zkr8000.invoicehub.matching.domain;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * The match of one invoice and what happened to it afterwards.
 *
 * <pre>
 * MATCHED ──────────────────────────────┐
 * DISPUTED ─ accept ─► ACCEPTED_BY_BUYER ├─► POSTED
 *          └ reject ─► REJECTED_BY_BUYER
 * </pre>
 */
public final class InvoiceMatch {

  private final UUID invoiceId;
  private final String supplierSiren;
  private final String invoiceNumber;
  private final String supplierCode;
  private final String buyerCode;
  private final List<Discrepancy> discrepancies;
  private final List<MatchOutcome.MatchedLine> matchedLines;
  private final Instant matchedAt;
  private MatchStatus status;
  private String decidedBy;
  private String decisionComment;
  private Instant decidedAt;
  private String x3DocumentNumber;

  private InvoiceMatch(
      UUID invoiceId,
      String supplierSiren,
      String invoiceNumber,
      String supplierCode,
      String buyerCode,
      List<Discrepancy> discrepancies,
      List<MatchOutcome.MatchedLine> matchedLines,
      Instant matchedAt,
      MatchStatus status) {
    this.invoiceId = Objects.requireNonNull(invoiceId, "invoiceId");
    this.supplierSiren = supplierSiren;
    this.invoiceNumber = invoiceNumber;
    this.supplierCode = supplierCode;
    this.buyerCode = buyerCode;
    this.discrepancies = List.copyOf(discrepancies);
    this.matchedLines = List.copyOf(matchedLines);
    this.matchedAt = Objects.requireNonNull(matchedAt, "matchedAt");
    this.status = Objects.requireNonNull(status, "status");
  }

  public static InvoiceMatch of(SupplierInvoice invoice, MatchOutcome outcome, Instant now) {
    return new InvoiceMatch(
        invoice.invoiceId(),
        invoice.supplierSiren(),
        invoice.invoiceNumber(),
        outcome.supplierCode(),
        outcome.buyerCode(),
        outcome.discrepancies(),
        outcome.matchedLines(),
        now,
        outcome.isMatched() ? MatchStatus.MATCHED : MatchStatus.DISPUTED);
  }

  /** Rebuilds a match from storage. */
  public static InvoiceMatch restore(
      UUID invoiceId,
      String supplierSiren,
      String invoiceNumber,
      String supplierCode,
      String buyerCode,
      List<Discrepancy> discrepancies,
      List<MatchOutcome.MatchedLine> matchedLines,
      Instant matchedAt,
      MatchStatus status,
      String decidedBy,
      String decisionComment,
      Instant decidedAt,
      String x3DocumentNumber) {
    var match =
        new InvoiceMatch(
            invoiceId,
            supplierSiren,
            invoiceNumber,
            supplierCode,
            buyerCode,
            discrepancies,
            matchedLines,
            matchedAt,
            status);
    match.decidedBy = decidedBy;
    match.decisionComment = decisionComment;
    match.decidedAt = decidedAt;
    match.x3DocumentNumber = x3DocumentNumber;
    return match;
  }

  /** The buyer's decision on a disputed invoice. */
  public void decide(BuyerDecision decision, String buyer, String comment, Instant now) {
    if (status != MatchStatus.DISPUTED) {
      throw new IllegalTransitionException(
          "Only a disputed invoice can be decided; this one is " + status);
    }
    Objects.requireNonNull(buyer, "buyer");
    this.status =
        decision == BuyerDecision.ACCEPT
            ? MatchStatus.ACCEPTED_BY_BUYER
            : MatchStatus.REJECTED_BY_BUYER;
    this.decidedBy = buyer;
    this.decisionComment = comment;
    this.decidedAt = now;
  }

  /** Sage X3 confirmed the posting. Repeated confirmations are ignored. */
  public void markPosted(String documentNumber) {
    if (status == MatchStatus.POSTED) {
      return;
    }
    if (!isReadyForPosting()) {
      throw new IllegalTransitionException("A " + status + " invoice cannot be posted");
    }
    this.status = MatchStatus.POSTED;
    this.x3DocumentNumber = documentNumber;
  }

  public boolean isReadyForPosting() {
    return status == MatchStatus.MATCHED || status == MatchStatus.ACCEPTED_BY_BUYER;
  }

  public UUID invoiceId() {
    return invoiceId;
  }

  public String supplierSiren() {
    return supplierSiren;
  }

  public String invoiceNumber() {
    return invoiceNumber;
  }

  public String supplierCode() {
    return supplierCode;
  }

  public String buyerCode() {
    return buyerCode;
  }

  public List<Discrepancy> discrepancies() {
    return discrepancies;
  }

  public List<MatchOutcome.MatchedLine> matchedLines() {
    return matchedLines;
  }

  public Instant matchedAt() {
    return matchedAt;
  }

  public MatchStatus status() {
    return status;
  }

  public String decidedBy() {
    return decidedBy;
  }

  public String decisionComment() {
    return decisionComment;
  }

  public Instant decidedAt() {
    return decidedAt;
  }

  public String x3DocumentNumber() {
    return x3DocumentNumber;
  }
}
