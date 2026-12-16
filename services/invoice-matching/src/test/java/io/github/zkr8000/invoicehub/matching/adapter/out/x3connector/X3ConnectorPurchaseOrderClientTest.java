package io.github.zkr8000.invoicehub.matching.adapter.out.x3connector;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static io.github.zkr8000.invoicehub.matching.MatchingFixtures.purchaseOrderJson;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import io.github.zkr8000.invoicehub.matching.application.PurchaseOrdersUnavailableException;
import io.github.zkr8000.invoicehub.matching.domain.PurchaseOrder;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.web.client.RestClient;

/**
 * Consumer side of the x3-connector API contract: the stub answers with the example the provider
 * checks its own responses against.
 */
class X3ConnectorPurchaseOrderClientTest {

  @RegisterExtension
  static final WireMockExtension x3Connector =
      WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

  private X3ConnectorPurchaseOrderClient client() {
    return new X3ConnectorPurchaseOrderClient(
        RestClient.builder()
            .baseUrl(x3Connector.baseUrl())
            .requestFactory(X3ConnectorPurchaseOrderClient.requestFactory(Duration.ofSeconds(2)))
            .build());
  }

  @Test
  void readsAPurchaseOrderFromTheContractExample() {
    x3Connector.stubFor(
        get(urlEqualTo("/internal/v1/purchase-orders/CF26000123"))
            .willReturn(okJson(purchaseOrderJson())));

    PurchaseOrder order = client().find("CF26000123").orElseThrow();

    assertThat(order.supplierCode()).isEqualTo("F0001");
    assertThat(order.buyerCode()).isEqualTo("ACH01");
    assertThat(order.line(2000).orElseThrow().netPrice()).isEqualByComparingTo("0.035");
    assertThat(order.line(1000).orElseThrow().invoiceableQuantity()).isEqualByComparingTo("100");
  }

  @Test
  void anUnknownOrderIsEmpty() {
    x3Connector.stubFor(
        get(urlEqualTo("/internal/v1/purchase-orders/CF00000000"))
            .willReturn(aResponse().withStatus(404)));

    assertThat(client().find("CF00000000")).isEmpty();
  }

  @Test
  void aServerErrorMeansTryAgainLater() {
    x3Connector.stubFor(
        get(urlEqualTo("/internal/v1/purchase-orders/CF26000123"))
            .willReturn(aResponse().withStatus(503)));

    assertThatThrownBy(() -> client().find("CF26000123"))
        .isInstanceOf(PurchaseOrdersUnavailableException.class);
  }
}
