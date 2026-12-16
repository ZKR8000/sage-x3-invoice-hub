package io.github.zkr8000.invoicehub.intake.application;

public class UnreadableInvoiceException extends RuntimeException {

  public UnreadableInvoiceException(String message) {
    super(message);
  }

  public UnreadableInvoiceException(String message, Throwable cause) {
    super(message, cause);
  }
}
