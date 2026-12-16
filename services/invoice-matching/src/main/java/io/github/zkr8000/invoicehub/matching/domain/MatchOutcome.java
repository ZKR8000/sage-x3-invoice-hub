package io.github.zkr8000.invoicehub.matching.domain;

import java.util.List;

/**
 * Result of matching one invoice.
 *
 * @param supplierCode Sage X3 code of the supplier, from the first order found (null if none)
 * @param buyerCode buyer of the first order found, who will handle a dispute (null if none)
 */
public record MatchOutcome(
    List<Discrepancy> discrepancies,
    List<MatchedLine> matchedLines,
    String supplierCode,
    String buyerCode) {

  public MatchOutcome {
    discrepancies = List.copyOf(discrepancies);
    matchedLines = List.copyOf(matchedLines);
  }

  public boolean isMatched() {
    return discrepancies.isEmpty();
  }

  public record MatchedLine(int invoiceLineNumber, String orderNumber, int orderLineNumber) {}
}
