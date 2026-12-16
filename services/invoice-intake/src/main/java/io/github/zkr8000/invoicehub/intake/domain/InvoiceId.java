package io.github.zkr8000.invoicehub.intake.domain;

import java.util.Objects;
import java.util.UUID;

public record InvoiceId(UUID value) {

  public InvoiceId {
    Objects.requireNonNull(value, "value");
  }

  public static InvoiceId newId() {
    return new InvoiceId(UUID.randomUUID());
  }

  @Override
  public String toString() {
    return value.toString();
  }
}
