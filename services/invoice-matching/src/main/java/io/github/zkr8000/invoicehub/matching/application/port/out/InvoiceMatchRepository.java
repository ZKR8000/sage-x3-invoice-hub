package io.github.zkr8000.invoicehub.matching.application.port.out;

import io.github.zkr8000.invoicehub.contracts.InvoiceSnapshot;
import io.github.zkr8000.invoicehub.matching.domain.InvoiceMatch;
import java.util.Optional;
import java.util.UUID;

public interface InvoiceMatchRepository {

  /** Stores a new match together with the invoice it was made for. */
  void add(InvoiceMatch match, InvoiceSnapshot invoice);

  /** Stores the new state of an existing match. */
  void update(InvoiceMatch match);

  Optional<InvoiceMatch> find(UUID invoiceId);

  /** The invoice a match was made for, as it was received. */
  Optional<InvoiceSnapshot> findInvoice(UUID invoiceId);
}
