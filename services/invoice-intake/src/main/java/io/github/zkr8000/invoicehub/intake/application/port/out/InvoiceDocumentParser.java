package io.github.zkr8000.invoicehub.intake.application.port.out;

import io.github.zkr8000.invoicehub.intake.domain.InvoiceContent;

/** Reads an invoice document in a given format. */
public interface InvoiceDocumentParser {

  /**
   * Reads the content of an invoice document; checking it is the domain's job.
   *
   * @throws io.github.zkr8000.invoicehub.intake.application.UnreadableInvoiceException if the
   *     document is not well-formed or not in the expected format
   */
  InvoiceContent parse(byte[] document);
}
