package io.github.zkr8000.invoicehub.matching.application.port.in;

import java.util.UUID;

public interface RecordPostingUseCase {

  void posted(UUID invoiceId, String x3DocumentNumber);
}
