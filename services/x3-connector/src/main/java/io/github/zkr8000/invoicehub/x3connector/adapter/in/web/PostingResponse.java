package io.github.zkr8000.invoicehub.x3connector.adapter.in.web;

import io.github.zkr8000.invoicehub.x3connector.domain.Posting;
import io.github.zkr8000.invoicehub.x3connector.domain.PostingStatus;
import java.time.Instant;
import java.util.UUID;

record PostingResponse(
    UUID invoiceId,
    String supplierSiren,
    String invoiceNumber,
    String supplierCode,
    PostingStatus status,
    String x3DocumentNumber,
    String rejectionReason,
    String x3Message,
    Instant recordedAt) {

  static PostingResponse of(Posting p) {
    return new PostingResponse(
        p.invoiceId(),
        p.supplierSiren(),
        p.supplierInvoiceNumber(),
        p.supplierCode(),
        p.status(),
        p.x3DocumentNumber(),
        p.rejectionReason(),
        p.x3Message(),
        p.recordedAt());
  }
}
