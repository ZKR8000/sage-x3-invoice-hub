package io.github.zkr8000.invoicehub.matching.application.port.out;

import io.github.zkr8000.invoicehub.contracts.InvoiceSnapshot;
import io.github.zkr8000.invoicehub.matching.domain.InvoiceMatch;

/** Announces match results, in the caller's transaction. */
public interface MatchEventPublisher {

  void matched(InvoiceMatch match, InvoiceSnapshot invoice);

  void disputed(InvoiceMatch match);
}
