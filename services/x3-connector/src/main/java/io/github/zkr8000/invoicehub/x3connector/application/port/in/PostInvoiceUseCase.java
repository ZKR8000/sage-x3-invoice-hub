package io.github.zkr8000.invoicehub.x3connector.application.port.in;

import io.github.zkr8000.invoicehub.contracts.InvoiceMatchedV1;
import io.github.zkr8000.invoicehub.x3connector.domain.Posting;
import java.util.UUID;

public interface PostInvoiceUseCase {

  /**
   * Creates the purchase invoice in Sage X3 unless it is already there. Safe to call again for the
   * same invoice.
   *
   * @throws io.github.zkr8000.invoicehub.x3connector.application.X3UnavailableException when Sage
   *     X3 cannot be reached; the caller retries later
   */
  Posting post(UUID invoiceId, InvoiceMatchedV1 matched);
}
