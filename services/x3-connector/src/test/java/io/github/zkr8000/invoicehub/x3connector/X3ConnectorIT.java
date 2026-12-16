package io.github.zkr8000.invoicehub.x3connector;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static io.github.zkr8000.invoicehub.x3connector.X3ConnectorFixtures.matched;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import io.github.zkr8000.invoicehub.contracts.EventEnvelope;
import io.github.zkr8000.invoicehub.contracts.InvoiceMatchedV1;
import io.github.zkr8000.invoicehub.contracts.InvoicePostedV1;
import io.github.zkr8000.invoicehub.contracts.Topics;
import io.github.zkr8000.invoicehub.messaging.EventSerializer;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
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
 * The connector against real PostgreSQL and Kafka, with Sage X3 stubbed: a matched invoice is
 * created once in Sage X3 even when the event is delivered twice, and the posting is announced.
 */
@SpringBootTest(properties = "invoicehub.messaging.outbox.relay-interval=PT0.2S")
@Testcontainers(disabledWithoutDocker = true)
class X3ConnectorIT {

  private static final String FOLDER = "/api1/x3/erp/DEMO";

  @Container @ServiceConnection
  static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

  @Container @ServiceConnection
  static final KafkaContainer kafka = new KafkaContainer("apache/kafka:4.1.1");

  @RegisterExtension
  static final WireMockExtension sageX3 =
      WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

  @DynamicPropertySource
  static void sageX3(DynamicPropertyRegistry registry) {
    registry.add("invoicehub.x3.base-url", sageX3::baseUrl);
    registry.add("invoicehub.x3.folder", () -> "DEMO");
  }

  @Autowired private KafkaTemplate<String, String> kafkaTemplate;
  @Autowired private EventSerializer serializer;

  @Test
  void postsAMatchedInvoiceOnceAndAnnouncesIt() throws Exception {
    sageX3.stubFor(
        get(urlPathEqualTo(FOLDER + "/PINVOICE")).willReturn(okJson("{\"$resources\":[]}")));
    sageX3.stubFor(
        post(urlEqualTo(FOLDER + "/PINVOICE"))
            .willReturn(
                aResponse()
                    .withStatus(201)
                    .withHeader("Content-Type", "application/json")
                    .withBody("{\"NUM\":\"FAF2612-000001\"}")));
    EventEnvelope<InvoiceMatchedV1> event =
        EventEnvelope.create(
            InvoiceMatchedV1.TYPE, UUID.randomUUID(), "it", Instant.now(), matched("20"));

    send(event);
    send(event);

    List<String> posted = poll(Topics.INVOICE_POSTED, 1);
    EventEnvelope<InvoicePostedV1> announced =
        serializer.read(posted.getFirst(), InvoicePostedV1.class);
    assertThat(announced.invoiceId()).isEqualTo(event.invoiceId());
    assertThat(announced.payload().x3DocumentNumber()).isEqualTo("FAF2612-000001");
    assertThat(sageX3.findAll(postRequestedFor(urlEqualTo(FOLDER + "/PINVOICE")))).hasSize(1);
  }

  private void send(EventEnvelope<InvoiceMatchedV1> event) throws Exception {
    kafkaTemplate
        .send(Topics.INVOICE_MATCHED, event.invoiceId().toString(), serializer.write(event))
        .get();
  }

  private static List<String> poll(String topic, int expected) {
    Map<String, Object> config =
        Map.of(
            ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
            kafka.getBootstrapServers(),
            ConsumerConfig.GROUP_ID_CONFIG,
            "it-" + topic,
            ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
            "earliest");
    var values = new ArrayList<String>();
    try (var consumer =
        new KafkaConsumer<>(config, new StringDeserializer(), new StringDeserializer())) {
      consumer.subscribe(List.of(topic));
      long deadline = System.nanoTime() + Duration.ofSeconds(30).toNanos();
      long settleUntil = Long.MAX_VALUE;
      while (System.nanoTime() < Math.min(deadline, settleUntil)) {
        consumer.poll(Duration.ofMillis(500)).forEach(r -> values.add(r.value()));
        if (values.size() >= expected && settleUntil == Long.MAX_VALUE) {
          settleUntil = System.nanoTime() + Duration.ofSeconds(3).toNanos();
        }
      }
    }
    assertThat(values).as("messages on " + topic).hasSize(expected);
    return values;
  }
}
