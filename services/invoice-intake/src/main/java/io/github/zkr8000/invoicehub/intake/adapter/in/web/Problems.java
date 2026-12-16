package io.github.zkr8000.invoicehub.intake.adapter.in.web;

import java.net.URI;

/** Problem types (RFC 9457) returned by the intake API. */
final class Problems {

  static final URI UNREADABLE_INVOICE = URI.create("/problems/unreadable-invoice");
  static final URI REJECTED_INVOICE = URI.create("/problems/rejected-invoice");
  static final URI DUPLICATE_INVOICE = URI.create("/problems/duplicate-invoice");
  static final URI INVOICE_NOT_FOUND = URI.create("/problems/invoice-not-found");

  private Problems() {}
}
