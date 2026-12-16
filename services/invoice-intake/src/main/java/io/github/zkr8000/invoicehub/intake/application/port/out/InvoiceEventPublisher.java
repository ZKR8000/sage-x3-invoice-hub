package io.github.zkr8000.invoicehub.intake.application.port.out;

import io.github.zkr8000.invoicehub.intake.domain.Invoice;

/** Announces received invoices to the other services, in the caller's transaction. */
public interface InvoiceEventPublisher {

  void invoiceReceived(Invoice invoice);
}
