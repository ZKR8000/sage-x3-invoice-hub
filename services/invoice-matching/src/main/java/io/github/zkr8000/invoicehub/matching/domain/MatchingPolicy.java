package io.github.zkr8000.invoicehub.matching.domain;

import io.github.zkr8000.invoicehub.kernel.Percentage;
import java.util.Objects;

/**
 * Tolerances of the match. A price above the order price by more than {@code priceTolerance} is a
 * discrepancy; a lower price never is.
 */
public record MatchingPolicy(Percentage priceTolerance) {

  public MatchingPolicy {
    Objects.requireNonNull(priceTolerance, "priceTolerance");
    if (priceTolerance.value().signum() < 0) {
      throw new IllegalArgumentException("Price tolerance cannot be negative");
    }
  }
}
