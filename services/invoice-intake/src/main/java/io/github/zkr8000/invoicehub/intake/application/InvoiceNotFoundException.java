package io.github.zkr8000.invoicehub.intake.application;

import io.github.zkr8000.invoicehub.intake.domain.InvoiceId;

public class InvoiceNotFoundException extends RuntimeException {

  public InvoiceNotFoundException(InvoiceId id) {
    super("No invoice " + id);
  }
}
