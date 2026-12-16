package io.github.zkr8000.invoicehub.matching.domain;

public enum MatchStatus {
  /** Every line matches: handed over for posting. */
  MATCHED,
  /** At least one discrepancy: waiting for the buyer. */
  DISPUTED,
  /** The buyer accepted the discrepancies: handed over for posting. */
  ACCEPTED_BY_BUYER,
  /** The buyer refused the invoice: it will not be posted. */
  REJECTED_BY_BUYER,
  /** Posted in Sage X3. */
  POSTED
}
