package io.github.zkr8000.invoicehub.matching.adapter.out.persistence;

import io.github.zkr8000.invoicehub.matching.domain.MatchStatus;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "invoice_match")
class InvoiceMatchJpaEntity {

  @Id
  @Column(name = "invoice_id")
  UUID invoiceId;

  @Column(name = "supplier_siren", nullable = false)
  String supplierSiren;

  @Column(name = "invoice_number", nullable = false)
  String invoiceNumber;

  @Column(name = "supplier_code")
  String supplierCode;

  @Column(name = "buyer_code")
  String buyerCode;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  MatchStatus status;

  @Column(name = "matched_at", nullable = false)
  Instant matchedAt;

  @Column(name = "decided_by")
  String decidedBy;

  @Column(name = "decision_comment")
  String decisionComment;

  @Column(name = "decided_at")
  Instant decidedAt;

  @Column(name = "x3_document_number")
  String x3DocumentNumber;

  /** The invoice as received, in the JSON of the published contract. */
  @Column(name = "invoice_document", nullable = false, columnDefinition = "text")
  String invoiceDocument;

  /** Optimistic lock: two buyers deciding at the same time cannot both win. */
  @Version Long version;

  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(name = "match_discrepancy", joinColumns = @JoinColumn(name = "invoice_id"))
  @OrderColumn(name = "position")
  List<DiscrepancyEmbeddable> discrepancies = new ArrayList<>();

  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(name = "matched_line", joinColumns = @JoinColumn(name = "invoice_id"))
  @OrderColumn(name = "position")
  List<MatchedLineEmbeddable> matchedLines = new ArrayList<>();
}
