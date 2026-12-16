package io.github.zkr8000.invoicehub.notification.application.port.in;

import io.github.zkr8000.invoicehub.contracts.InvoiceDisputedV1;
import io.github.zkr8000.invoicehub.contracts.InvoicePostingFailedV1;
import java.util.UUID;

public interface NotifyUseCase {

  void disputed(UUID invoiceId, InvoiceDisputedV1 event);

  void postingFailed(UUID invoiceId, InvoicePostingFailedV1 event);
}
