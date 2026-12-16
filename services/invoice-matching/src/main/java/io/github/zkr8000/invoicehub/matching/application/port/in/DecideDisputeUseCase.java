package io.github.zkr8000.invoicehub.matching.application.port.in;

import io.github.zkr8000.invoicehub.matching.domain.BuyerDecision;
import io.github.zkr8000.invoicehub.matching.domain.InvoiceMatch;
import java.util.UUID;

public interface DecideDisputeUseCase {

  /**
   * Records the buyer's decision on a disputed invoice. An accepted invoice is handed over for
   * posting.
   *
   * @throws io.github.zkr8000.invoicehub.matching.application.NotYourInvoiceException if the actor
   *     is neither the order's buyer nor an administrator
   */
  InvoiceMatch decide(UUID invoiceId, BuyerDecision decision, Actor actor, String comment);

  /** Who decides: user name, buyer code (may be null) and whether they are an administrator. */
  record Actor(String username, String buyerCode, boolean administrator) {}
}
