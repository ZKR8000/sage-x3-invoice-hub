package io.github.zkr8000.invoicehub.x3connector.application.port.in;

import io.github.zkr8000.invoicehub.x3connector.domain.Posting;
import java.util.UUID;

public interface FindPostingUseCase {

  Posting find(UUID invoiceId);
}
