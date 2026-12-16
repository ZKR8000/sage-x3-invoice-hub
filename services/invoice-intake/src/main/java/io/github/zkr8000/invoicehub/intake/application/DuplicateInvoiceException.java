package io.github.zkr8000.invoicehub.intake.application;

public class DuplicateInvoiceException extends RuntimeException {

  private final String supplierSiren;
  private final String invoiceNumber;

  public DuplicateInvoiceException(String supplierSiren, String invoiceNumber) {
    super(
        "Invoice %s from supplier %s was already received".formatted(invoiceNumber, supplierSiren));
    this.supplierSiren = supplierSiren;
    this.invoiceNumber = invoiceNumber;
  }

  public String supplierSiren() {
    return supplierSiren;
  }

  public String invoiceNumber() {
    return invoiceNumber;
  }
}
