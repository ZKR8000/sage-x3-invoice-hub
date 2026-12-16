package io.github.zkr8000.invoicehub.matching.adapter.out.persistence;

import io.github.zkr8000.invoicehub.matching.domain.DiscrepancyKind;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.math.BigDecimal;

@Embeddable
class DiscrepancyEmbeddable {

  @Column(name = "line_number")
  Integer lineNumber;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  DiscrepancyKind kind;

  BigDecimal expected;

  BigDecimal actual;

  @Column(name = "variance_percent")
  BigDecimal variancePercent;

  @Column(nullable = false)
  String message;
}
