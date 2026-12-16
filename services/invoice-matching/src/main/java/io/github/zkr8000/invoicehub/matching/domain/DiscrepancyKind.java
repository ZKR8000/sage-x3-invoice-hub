package io.github.zkr8000.invoicehub.matching.domain;

public enum DiscrepancyKind {
  PRICE_ABOVE_TOLERANCE,
  QUANTITY_ABOVE_RECEIVED,
  SUPPLIER_MISMATCH,
  ORDER_NOT_FOUND,
  ORDER_LINE_NOT_FOUND,
  NO_ORDER_REFERENCE
}
