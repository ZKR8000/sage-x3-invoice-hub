package io.github.zkr8000.invoicehub.x3connector.application.port.out;

import io.github.zkr8000.invoicehub.contracts.PurchaseOrderView;
import io.github.zkr8000.invoicehub.x3connector.domain.PurchaseInvoiceDraft;
import java.util.Optional;

/**
 * Everything the hub needs from Sage X3. Implementations throw {@code X3UnavailableException} for
 * outages and {@code X3RejectedException} for business refusals.
 */
public interface SageX3Gateway {

  Optional<PurchaseOrderView> findPurchaseOrder(String orderNumber);

  /** Number of the purchase invoice already entered for this supplier reference, if any. */
  Optional<String> findPurchaseInvoice(String supplierCode, String supplierInvoiceNumber);

  /** Creates the purchase invoice and returns its Sage X3 number. */
  String createPurchaseInvoice(PurchaseInvoiceDraft draft);
}
