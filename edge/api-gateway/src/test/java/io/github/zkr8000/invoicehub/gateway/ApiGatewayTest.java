package io.github.zkr8000.invoicehub.gateway;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.any;
import static com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.matching;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.RestClient;

/** The real gateway on a port, the four services stubbed by WireMock. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiGatewayTest {

  @RegisterExtension
  static final WireMockExtension intake =
      WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

  @RegisterExtension
  static final WireMockExtension matchingService =
      WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

  @RegisterExtension
  static final WireMockExtension connector =
      WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

  @RegisterExtension
  static final WireMockExtension notification =
      WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

  @DynamicPropertySource
  static void services(DynamicPropertyRegistry registry) {
    registry.add("invoicehub.gateway.services.intake", intake::baseUrl);
    registry.add("invoicehub.gateway.services.matching", matchingService::baseUrl);
    registry.add("invoicehub.gateway.services.x3-connector", connector::baseUrl);
    registry.add("invoicehub.gateway.services.notification", notification::baseUrl);
  }

  @MockitoBean private JwtDecoder jwtDecoder;

  @LocalServerPort private int port;

  private RestClient client;

  @BeforeEach
  void setUp() {
    client =
        RestClient.builder()
            .baseUrl("http://localhost:" + port)
            .defaultStatusHandler(status -> true, (request, response) -> {})
            .build();
    when(jwtDecoder.decode(anyString()))
        .thenReturn(
            Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject("c.fabre")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build());
  }

  @Test
  void routesEachApiToItsServiceWithTheTokenAndACorrelationId() {
    matchingService.stubFor(any(anyUrl()).willReturn(okJson("{\"status\":\"MATCHED\"}")));

    ResponseEntity<String> response =
        client
            .get()
            .uri("/api/v1/matches/0b6f9a4e-2d0e-4c55-8f3b-1c9a7e5d2f41")
            .header("Authorization", "Bearer token")
            .retrieve()
            .toEntity(String.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).contains("MATCHED");
    assertThat(response.getHeaders().getFirst("X-Correlation-Id")).isNotBlank();
    matchingService.verify(
        anyRequestedFor(urlEqualTo("/api/v1/matches/0b6f9a4e-2d0e-4c55-8f3b-1c9a7e5d2f41"))
            .withHeader("Authorization", equalTo("Bearer token"))
            .withHeader("X-Correlation-Id", matching("[0-9a-f-]{36}")));
  }

  @Test
  void keepsAValidCorrelationIdAndReplacesAnUnsafeOne() {
    connector.stubFor(any(anyUrl()).willReturn(okJson("{}")));

    client
        .get()
        .uri("/api/v1/postings/1")
        .header("Authorization", "Bearer token")
        .header("X-Correlation-Id", "abc-123")
        .retrieve()
        .toBodilessEntity();
    client
        .get()
        .uri("/api/v1/postings/2")
        .header("Authorization", "Bearer token")
        .header("X-Correlation-Id", "abc 123 <script>")
        .retrieve()
        .toBodilessEntity();

    connector.verify(
        anyRequestedFor(urlEqualTo("/api/v1/postings/1"))
            .withHeader("X-Correlation-Id", equalTo("abc-123")));
    connector.verify(
        anyRequestedFor(urlEqualTo("/api/v1/postings/2"))
            .withHeader("X-Correlation-Id", matching("[0-9a-f-]{36}")));
  }

  @Test
  void refusesRequestsWithoutToken() {
    var response = client.get().uri("/api/v1/postings/1").retrieve().toBodilessEntity();

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    connector.verify(0, anyRequestedFor(anyUrl()));
  }

  @Test
  void internalEndpointsAreNotExposed() {
    connector.stubFor(any(anyUrl()).willReturn(okJson("{}")));

    var response =
        client
            .get()
            .uri("/internal/v1/purchase-orders/CF26000123")
            .header("Authorization", "Bearer token")
            .retrieve()
            .toBodilessEntity();

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    connector.verify(0, anyRequestedFor(anyUrl()));
  }

  @Test
  void passesTheStatusOfTheServiceThrough() {
    intake.stubFor(
        any(anyUrl())
            .willReturn(
                aResponse()
                    .withStatus(422)
                    .withHeader("Content-Type", "application/problem+json")
                    .withBody("{\"type\":\"/problems/rejected-invoice\"}")));

    var response =
        client
            .post()
            .uri("/api/v1/invoices")
            .header("Authorization", "Bearer token")
            .header("Content-Type", "application/xml")
            .body("<Invoice/>")
            .retrieve()
            .toEntity(String.class);

    assertThat(response.getStatusCode().value()).isEqualTo(422);
    assertThat(response.getBody()).contains("rejected-invoice");
  }
}
