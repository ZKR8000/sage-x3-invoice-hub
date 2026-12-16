package io.github.zkr8000.invoicehub.matching.application;

public class NotYourInvoiceException extends RuntimeException {

  public NotYourInvoiceException(String username, String buyerCode) {
    super("%s is not the buyer (%s) of this invoice's order".formatted(username, buyerCode));
  }
}
