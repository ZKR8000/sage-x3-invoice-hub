package io.github.zkr8000.invoicehub.notification.domain;

public enum NotificationStatus {
  PENDING,
  SENT,
  /** Every attempt failed; it stays visible for a person to follow up. */
  ABANDONED
}
