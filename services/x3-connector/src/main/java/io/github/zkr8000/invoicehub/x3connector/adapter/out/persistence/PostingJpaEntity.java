package io.github.zkr8000.invoicehub.x3connector.adapter.out.persistence;

import io.github.zkr8000.invoicehub.x3connector.domain.PostingStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "posting")
class PostingJpaEntity {

  @Id
  @Column(name = "invoice_id")
  UUID invoiceId;

  @Column(name = "supplier_siren", nullable = false)
  String supplierSiren;

  @Column(name = "supplier_invoice_number", nullable = false)
  String supplierInvoiceNumber;

  @Column(name = "supplier_code")
  String supplierCode;

  @Column(name = "buyer_code")
  String buyerCode;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  PostingStatus status;

  @Column(name = "x3_document_number")
  String x3DocumentNumber;

  @Column(name = "rejection_reason")
  String rejectionReason;

  @Column(name = "x3_message")
  String x3Message;

  @Column(name = "recorded_at", nullable = false)
  Instant recordedAt;
}
