package io.github.zkr8000.invoicehub.matching.application;

/** The purchase order source did not answer; the invoice is matched again later. */
public class PurchaseOrdersUnavailableException extends RuntimeException {

  public PurchaseOrdersUnavailableException(String message, Throwable cause) {
    super(message, cause);
  }
}
