package io.github.zkr8000.invoicehub.intake.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
class RejectionReasonEmbeddable {

  @Column(nullable = false)
  String code;

  @Column(nullable = false)
  String field;

  @Column(nullable = false)
  String message;
}
