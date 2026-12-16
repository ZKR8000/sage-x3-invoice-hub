package io.github.zkr8000.invoicehub.x3connector.application;

import java.util.UUID;

public class PostingNotFoundException extends RuntimeException {

  public PostingNotFoundException(UUID invoiceId) {
    super("Invoice " + invoiceId + " has not been handed to Sage X3");
  }
}
