package io.github.zkr8000.invoicehub.matching.application.port.in;

import io.github.zkr8000.invoicehub.contracts.InvoiceSnapshot;
import io.github.zkr8000.invoicehub.matching.domain.InvoiceMatch;
import java.util.UUID;

public interface MatchInvoiceUseCase {

  /**
   * Matches a received invoice against its orders and announces the result. Matching the same
   * invoice again returns the first result and announces nothing.
   */
  InvoiceMatch match(UUID invoiceId, InvoiceSnapshot invoice);
}
