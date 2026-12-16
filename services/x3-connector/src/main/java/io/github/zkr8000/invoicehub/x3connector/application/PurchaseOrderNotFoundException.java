package io.github.zkr8000.invoicehub.x3connector.application;

public class PurchaseOrderNotFoundException extends RuntimeException {

  public PurchaseOrderNotFoundException(String orderNumber) {
    super("No purchase order " + orderNumber + " in Sage X3");
  }
}
