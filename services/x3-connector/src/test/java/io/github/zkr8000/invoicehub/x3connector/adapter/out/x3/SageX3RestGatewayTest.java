package io.github.zkr8000.invoicehub.x3connector.adapter.out.x3;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static io.github.zkr8000.invoicehub.x3connector.X3ConnectorFixtures.resource;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.zkr8000.invoicehub.contracts.PurchaseOrderView;
import io.github.zkr8000.invoicehub.x3connector.application.X3RejectedException;
import io.github.zkr8000.invoicehub.x3connector.application.X3UnavailableException;
import io.github.zkr8000.invoicehub.x3connector.domain.PurchaseInvoiceDraft;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

class SageX3RestGatewayTest {

  private static final String FOLDER = "/api1/x3/erp/DEMO";

  @RegisterExtension
  static final WireMockExtension x3 =
      WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

  private final CircuitBreaker breaker =
      CircuitBreaker.of(
          "test",
          CircuitBreakerConfig.custom()
              .slidingWindowSize(4)
              .minimumNumberOfCalls(4)
              .failureRateThreshold(50)
              .waitDurationInOpenState(Duration.ofMinutes(1))
              .recordExceptions(X3UnavailableException.class)
              .build());

  private final SageX3RestGateway gateway =
      new SageX3RestGateway(
          RestClient.builder()
              .baseUrl(x3.baseUrl())
              .requestFactory(SageX3RestGateway.requestFactory(Duration.ofSeconds(2)))
              .defaultHeaders(h -> h.setBasicAuth("hub", "secret"))
              .build(),
          "DEMO",
          breaker,
          new RetryTemplate(
              RetryPolicy.builder()
                  .maxRetries(2)
                  .delay(Duration.ofMillis(10))
                  .predicate(e -> e instanceof X3UnavailableException)
                  .build()));

  @Test
  void translatesAPurchaseOrderIntoTheContractOfTheHub() throws Exception {
    x3.stubFor(
        get(urlEqualTo(FOLDER + "/PORDER('CF26000123')"))
            .withBasicAuth("hub", "secret")
            .willReturn(okJson(resource("contracts/x3/PORDER-CF26000123.json"))));
    x3.stubFor(
        get(urlEqualTo(FOLDER + "/BPSUPPLIER('F0001')"))
            .willReturn(okJson(resource("contracts/x3/BPSUPPLIER-F0001.json"))));

    PurchaseOrderView order = gateway.findPurchaseOrder("CF26000123").orElseThrow();

    var json = JsonMapper.builder().build();
    assertThat(json.readTree(json.writeValueAsString(order)))
        .isEqualTo(json.readTree(resource("contracts/http/purchase-order-CF26000123.json")));
  }

  @Test
  void anUnknownOrderIsEmpty() {
    x3.stubFor(
        get(urlEqualTo(FOLDER + "/PORDER('CF00000000')")).willReturn(aResponse().withStatus(404)));

    assertThat(gateway.findPurchaseOrder("CF00000000")).isEmpty();
  }

  @Test
  void findsAnInvoiceAlreadyEnteredForTheSupplierReference() {
    x3.stubFor(
        get(urlPathEqualTo(FOLDER + "/PINVOICE"))
            .withQueryParam("where", equalTo("BPR eq 'F0001' and BPRVCR eq 'L''Atelier-1'"))
            .willReturn(okJson("{\"$resources\":[{\"NUM\":\"FAF2612-000777\"}]}")));

    assertThat(gateway.findPurchaseInvoice("F0001", "L'Atelier-1")).contains("FAF2612-000777");
  }

  @Test
  void sendsTheInvoiceInSageX3FieldsAndReturnsItsNumber() {
    x3.stubFor(
        post(urlEqualTo(FOLDER + "/PINVOICE"))
            .withRequestBody(
                equalToJson(
                    """
                    {"BPR":"F0001","BPRVCR":"FA-2026-0042","BPRDAT":"2026-11-20","DUDDAT":"2026-12-20",
                     "CUR":"EUR","AMTNOT":195.00,"AMTATI":234.00,
                     "LINES":[{"ITMREF":"EMB-0001","QTYUOM":100,"NETPRI":1.25,"VACITM":"NOR",
                               "POHNUM":"CF26000123","POPLIN":1000}]}
                    """))
            .willReturn(
                aResponse()
                    .withStatus(201)
                    .withHeader("Content-Type", "application/json")
                    .withBody("{\"NUM\":\"FAF2612-000001\"}")));

    assertThat(gateway.createPurchaseInvoice(draft())).isEqualTo("FAF2612-000001");
  }

  @Test
  void aRefusalCarriesTheDiagnosesOfSageX3() {
    x3.stubFor(
        post(urlEqualTo(FOLDER + "/PINVOICE"))
            .willReturn(
                aResponse()
                    .withStatus(400)
                    .withHeader("Content-Type", "application/json")
                    .withBody(
                        "{\"$diagnoses\":[{\"$severity\":\"error\",\"$message\":\"Période comptable fermée\"}]}")));

    assertThatThrownBy(() -> gateway.createPurchaseInvoice(draft()))
        .isInstanceOfSatisfying(
            X3RejectedException.class,
            e -> assertThat(e.x3Message()).isEqualTo("Période comptable fermée"));
  }

  @Test
  void readsAreRetriedBeforeReportingAnOutage() {
    x3.stubFor(
        get(urlEqualTo(FOLDER + "/PORDER('CF26000123')")).willReturn(aResponse().withStatus(503)));

    assertThatThrownBy(() -> gateway.findPurchaseOrder("CF26000123"))
        .isInstanceOf(X3UnavailableException.class);
    x3.verify(3, getRequestedFor(urlEqualTo(FOLDER + "/PORDER('CF26000123')")));
  }

  @Test
  void refusedCredentialsAreAnOutageNotABusinessRefusal() {
    x3.stubFor(post(urlEqualTo(FOLDER + "/PINVOICE")).willReturn(aResponse().withStatus(401)));

    assertThatThrownBy(() -> gateway.createPurchaseInvoice(draft()))
        .isInstanceOf(X3UnavailableException.class)
        .hasMessageContaining("service account");
  }

  @Test
  void stopsCallingSageX3OnceTheCircuitIsOpen() {
    x3.stubFor(post(urlEqualTo(FOLDER + "/PINVOICE")).willReturn(aResponse().withStatus(500)));
    for (int i = 0; i < 4; i++) {
      assertThatThrownBy(() -> gateway.createPurchaseInvoice(draft()))
          .isInstanceOf(X3UnavailableException.class);
    }

    assertThatThrownBy(() -> gateway.createPurchaseInvoice(draft()))
        .isInstanceOf(X3UnavailableException.class)
        .hasMessageContaining("circuit breaker is open");
    assertThat(x3.findAll(postRequestedFor(urlEqualTo(FOLDER + "/PINVOICE")))).hasSize(4);
  }

  private static PurchaseInvoiceDraft draft() {
    return new PurchaseInvoiceDraft(
        "F0001",
        "FA-2026-0042",
        LocalDate.of(2026, 11, 20),
        LocalDate.of(2026, 12, 20),
        "EUR",
        new BigDecimal("195.00"),
        new BigDecimal("234.00"),
        List.of(
            new PurchaseInvoiceDraft.Line(
                "EMB-0001",
                new BigDecimal("100"),
                new BigDecimal("1.25"),
                "NOR",
                "CF26000123",
                1000)));
  }
}
