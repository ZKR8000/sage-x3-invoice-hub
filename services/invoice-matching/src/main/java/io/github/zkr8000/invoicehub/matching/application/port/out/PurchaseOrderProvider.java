package io.github.zkr8000.invoicehub.matching.application.port.out;

import io.github.zkr8000.invoicehub.matching.domain.PurchaseOrder;
import java.util.Optional;

public interface PurchaseOrderProvider {

  /**
   * Returns the order with what was received and already invoiced on each line, or empty if it does
   * not exist.
   *
   * @throws io.github.zkr8000.invoicehub.matching.application.PurchaseOrdersUnavailableException if
   *     the source cannot answer now; the caller retries later
   */
  Optional<PurchaseOrder> find(String orderNumber);
}
