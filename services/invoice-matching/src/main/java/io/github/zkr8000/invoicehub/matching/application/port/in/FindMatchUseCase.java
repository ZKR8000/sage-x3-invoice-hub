package io.github.zkr8000.invoicehub.matching.application.port.in;

import io.github.zkr8000.invoicehub.matching.domain.InvoiceMatch;
import java.util.UUID;

public interface FindMatchUseCase {

  InvoiceMatch find(UUID invoiceId);
}
