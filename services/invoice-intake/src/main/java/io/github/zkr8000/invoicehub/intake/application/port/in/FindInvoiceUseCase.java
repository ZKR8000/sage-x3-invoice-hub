package io.github.zkr8000.invoicehub.intake.application.port.in;

import io.github.zkr8000.invoicehub.intake.domain.Invoice;
import io.github.zkr8000.invoicehub.intake.domain.InvoiceId;

public interface FindInvoiceUseCase {

  /**
   * @throws io.github.zkr8000.invoicehub.intake.application.InvoiceNotFoundException if unknown
   */
  Invoice find(InvoiceId id);
}
