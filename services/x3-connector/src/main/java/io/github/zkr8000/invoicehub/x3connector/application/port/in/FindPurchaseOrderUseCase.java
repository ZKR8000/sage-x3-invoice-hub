package io.github.zkr8000.invoicehub.x3connector.application.port.in;

import io.github.zkr8000.invoicehub.contracts.PurchaseOrderView;

public interface FindPurchaseOrderUseCase {

  PurchaseOrderView find(String orderNumber);
}
