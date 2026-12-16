package io.github.zkr8000.invoicehub.intake.application.port.out;

import io.github.zkr8000.invoicehub.intake.domain.Invoice;
import io.github.zkr8000.invoicehub.intake.domain.InvoiceId;
import java.util.Optional;

public interface InvoiceRepository {

  void save(Invoice invoice);

  Optional<Invoice> findById(InvoiceId id);

  /** Whether an invoice with this supplier and number was already received (not rejected). */
  boolean existsReceived(String supplierSiren, String invoiceNumber);
}
