package io.github.zkr8000.invoicehub.intake.adapter.out.persistence;

import io.github.zkr8000.invoicehub.intake.domain.InvoiceStatus;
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
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Persistence shape of an invoice. Kept apart from the domain class on purpose (ADR 5). */
@Entity
@Table(name = "invoice")
class InvoiceJpaEntity {

  @Id UUID id;

  @Column(name = "supplier_siren")
  String supplierSiren;

  @Column(name = "supplier_name")
  String supplierName;

  @Column(name = "buyer_siren")
  String buyerSiren;

  @Column(name = "invoice_number")
  String invoiceNumber;

  @Column(name = "issue_date")
  LocalDate issueDate;

  @Column(name = "due_date")
  LocalDate dueDate;

  String currency;

  @Column(name = "total_excl_vat")
  BigDecimal totalExclVat;

  @Column(name = "total_vat")
  BigDecimal totalVat;

  @Column(name = "total_incl_vat")
  BigDecimal totalInclVat;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  InvoiceStatus status;

  @Column(name = "received_at", nullable = false)
  Instant receivedAt;

  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(name = "invoice_line", joinColumns = @JoinColumn(name = "invoice_id"))
  @OrderColumn(name = "position")
  List<InvoiceLineEmbeddable> lines = new ArrayList<>();

  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(
      name = "invoice_rejection_reason",
      joinColumns = @JoinColumn(name = "invoice_id"))
  @OrderColumn(name = "position")
  List<RejectionReasonEmbeddable> rejectionReasons = new ArrayList<>();
}
