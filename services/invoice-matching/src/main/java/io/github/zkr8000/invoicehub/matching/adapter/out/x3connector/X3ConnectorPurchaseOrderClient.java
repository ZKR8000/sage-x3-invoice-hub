package io.github.zkr8000.invoicehub.matching.adapter.out.x3connector;

import io.github.zkr8000.invoicehub.contracts.PurchaseOrderView;
import io.github.zkr8000.invoicehub.matching.application.PurchaseOrdersUnavailableException;
import io.github.zkr8000.invoicehub.matching.application.port.out.PurchaseOrderProvider;
import io.github.zkr8000.invoicehub.matching.domain.OrderLine;
import io.github.zkr8000.invoicehub.matching.domain.PurchaseOrder;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Reads purchase orders from x3-connector. A 404 means the order does not exist; any other failure
 * means x3-connector or Sage X3 cannot answer now, and the event is retried.
 */
public class X3ConnectorPurchaseOrderClient implements PurchaseOrderProvider {

  static final String PATH = "/internal/v1/purchase-orders/{number}";

  private final RestClient restClient;

  public X3ConnectorPurchaseOrderClient(RestClient restClient) {
    this.restClient = restClient;
  }

  @Override
  public Optional<PurchaseOrder> find(String orderNumber) {
    try {
      PurchaseOrderView view =
          restClient.get().uri(PATH, orderNumber).retrieve().body(PurchaseOrderView.class);
      return Optional.ofNullable(view).map(X3ConnectorPurchaseOrderClient::toDomain);
    } catch (HttpClientErrorException e) {
      if (e.getStatusCode().isSameCodeAs(HttpStatus.NOT_FOUND)) {
        return Optional.empty();
      }
      throw new PurchaseOrdersUnavailableException(
          "x3-connector refused the request for order " + orderNumber + ": " + e.getStatusCode(),
          e);
    } catch (RestClientException e) {
      throw new PurchaseOrdersUnavailableException(
          "x3-connector unavailable for order " + orderNumber, e);
    }
  }

  private static PurchaseOrder toDomain(PurchaseOrderView view) {
    return new PurchaseOrder(
        view.orderNumber(),
        view.supplierSiren(),
        view.supplierCode(),
        view.buyerCode(),
        view.lines().stream()
            .map(l ->
                new OrderLine(
                    l.lineNumber(),
                    l.itemCode(),
                    l.netPrice(),
                    l.orderedQuantity(),
                    l.receivedQuantity(),
                    l.invoicedQuantity()))
            .toList());
  }
}
