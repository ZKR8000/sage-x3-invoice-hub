package io.github.zkr8000.invoicehub.matching.application;

import java.util.UUID;

public class MatchNotFoundException extends RuntimeException {

  public MatchNotFoundException(UUID invoiceId) {
    super("No match for invoice " + invoiceId);
  }
}
