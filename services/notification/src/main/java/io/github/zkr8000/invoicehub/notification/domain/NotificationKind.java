package io.github.zkr8000.invoicehub.notification.domain;

public enum NotificationKind {
  /** A buyer must accept or reject a disputed invoice. */
  DISPUTE_TO_DECIDE,
  /** Sage X3 refused a matched invoice; accounts payable must correct it. */
  POSTING_REFUSED
}
