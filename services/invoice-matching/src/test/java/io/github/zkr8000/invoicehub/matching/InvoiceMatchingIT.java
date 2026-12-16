package io.github.zkr8000.invoicehub.matching;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static io.github.zkr8000.invoicehub.matching.MatchingFixtures.invoice;
import static io.github.zkr8000.invoicehub.matching.MatchingFixtures.purchaseOrderJson;
import static io.github.zkr8000.invoicehub.testsupport.KafkaTopicReader.read;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import io.github.zkr8000.invoicehub.contracts.EventEnvelope;
import io.github.zkr8000.invoicehub.contracts.InvoiceDisputedV1;
import io.github.zkr8000.invoicehub.contracts.InvoiceMatchedV1;
import io.github.zkr8000.invoicehub.contracts.InvoiceReceivedV1;
import io.github.zkr8000.invoicehub.contracts.Topics;
import io.github.zkr8000.invoicehub.messaging.EventSerializer;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * The service against real PostgreSQL and Kafka, with x3-connector and the token endpoint stubbed:
 * a received invoice is matched or disputed, and a redelivered event changes nothing.
 */
@SpringBootTest(properties = "invoicehub.messaging.outbox.relay-interval=PT0.2S")
@Testcontainers(disabledWithoutDocker = true)
class InvoiceMatchingIT {

  @Container @ServiceConnection
  static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

  @Container @ServiceConnection
  static final KafkaContainer kafka = new KafkaContainer("apache/kafka:4.1.1");

  @RegisterExtension
  static final WireMockExtension x3Connector =
      WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

  @DynamicPropertySource
  static void stubs(DynamicPropertyRegistry registry) {
    registry.add("invoicehub.matching.x3-connector-url", x3Connector::baseUrl);
    registry.add(
        "spring.security.oauth2.client.provider.keycloak.token-uri",
        () -> x3Connector.baseUrl() + "/token");
  }

  @Autowired private KafkaTemplate<String, String> kafkaTemplate;
  @Autowired private EventSerializer serializer;

  @Test
  void matchesAReceivedInvoiceOnceAndDisputesAPriceAboveTolerance() throws Exception {
    x3Connector.stubFor(
        post(urlEqualTo("/token"))
            .willReturn(
                okJson(
                    "{\"access_token\":\"test-token\",\"token_type\":\"Bearer\",\"expires_in\":300}")));
    x3Connector.stubFor(
        get(urlEqualTo("/internal/v1/purchase-orders/CF26000123"))
            .withHeader("Authorization", equalTo("Bearer test-token"))
            .willReturn(okJson(purchaseOrderJson())));

    var good = received(invoice("1.25"));
    var tooExpensive = received(invoice("1.30"));
    send(good);
    send(good);
    send(tooExpensive);

    List<String> matched = read(kafka.getBootstrapServers(), Topics.INVOICE_MATCHED, 1);
    assertThat(matched).hasSize(1);
    EventEnvelope<InvoiceMatchedV1> event =
        serializer.read(matched.getFirst(), InvoiceMatchedV1.class);
    assertThat(event.invoiceId()).isEqualTo(good.invoiceId());
    assertThat(event.payload().supplierCode()).isEqualTo("F0001");

    List<String> disputed = read(kafka.getBootstrapServers(), Topics.INVOICE_DISPUTED, 1);
    EventEnvelope<InvoiceDisputedV1> dispute =
        serializer.read(disputed.getFirst(), InvoiceDisputedV1.class);
    assertThat(dispute.invoiceId()).isEqualTo(tooExpensive.invoiceId());
    assertThat(dispute.payload().buyerCode()).isEqualTo("ACH01");
  }

  private static EventEnvelope<InvoiceReceivedV1> received(
      io.github.zkr8000.invoicehub.contracts.InvoiceSnapshot invoice) {
    return EventEnvelope.create(
        InvoiceReceivedV1.TYPE,
        UUID.randomUUID(),
        "it",
        Instant.now(),
        new InvoiceReceivedV1(invoice));
  }

  private void send(EventEnvelope<InvoiceReceivedV1> event) throws Exception {
    kafkaTemplate
        .send(Topics.INVOICE_RECEIVED, event.invoiceId().toString(), serializer.write(event))
        .get();
  }
}
