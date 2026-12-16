package io.github.zkr8000.invoicehub.intake.application.port.in;

import io.github.zkr8000.invoicehub.intake.domain.Invoice;

public interface ReceiveInvoiceUseCase {

  /**
   * Reads, checks and stores an invoice document. A consistent invoice is announced to the other
   * services; an inconsistent one is stored as rejected with its reasons.
   *
   * @throws io.github.zkr8000.invoicehub.intake.application.UnreadableInvoiceException if the
   *     document cannot be read
   * @throws io.github.zkr8000.invoicehub.intake.application.DuplicateInvoiceException if the
   *     supplier already sent an invoice with this number
   */
  Invoice receive(byte[] document);
}
