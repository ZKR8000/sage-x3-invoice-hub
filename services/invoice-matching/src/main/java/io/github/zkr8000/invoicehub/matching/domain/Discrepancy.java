package io.github.zkr8000.invoicehub.matching.domain;

import java.math.BigDecimal;

/**
 * A reason why an invoice does not match. {@code lineNumber} is null for a reason that concerns the
 * whole invoice; {@code expected}, {@code actual} and {@code variancePercent} are filled when they
 * apply.
 */
public record Discrepancy(
    Integer lineNumber,
    DiscrepancyKind kind,
    BigDecimal expected,
    BigDecimal actual,
    BigDecimal variancePercent,
    String message) {}
