package io.github.zkr8000.invoicehub.notification;

import static io.github.zkr8000.invoicehub.notification.NotificationFixtures.disputed;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.ServerSetupTest;
import io.github.zkr8000.invoicehub.contracts.EventEnvelope;
import io.github.zkr8000.invoicehub.contracts.InvoiceDisputedV1;
import io.github.zkr8000.invoicehub.contracts.Topics;
import io.github.zkr8000.invoicehub.messaging.EventSerializer;
import java.time.Duration;
import java.time.Instant;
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
 * A dispute read from Kafka ends up as one e-mail to the buyer, through PostgreSQL and a real SMTP
 * server, even when the event is delivered twice.
 */
@SpringBootTest(properties = "invoicehub.notification.dispatch-interval=PT0.2S")
@Testcontainers(disabledWithoutDocker = true)
class NotificationIT {

  @Container @ServiceConnection
  static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

  @Container @ServiceConnection
  static final KafkaContainer kafka = new KafkaContainer("apache/kafka:4.1.1");

  /**
   * Started once for the class, before the Spring context reads its port. With the default
   * per-method lifecycle the server would not exist yet when the context starts.
   */
  @RegisterExtension
  static final GreenMailExtension smtp =
      new GreenMailExtension(ServerSetupTest.SMTP.dynamicPort()).withPerMethodLifecycle(false);

  @DynamicPropertySource
  static void smtpServer(DynamicPropertyRegistry registry) {
    registry.add("spring.mail.host", () -> "localhost");
    registry.add("spring.mail.port", () -> smtp.getSmtp().getPort());
  }

  @Autowired private KafkaTemplate<String, String> kafkaTemplate;
  @Autowired private EventSerializer serializer;

  @Test
  void emailsTheBuyerOnceAboutADispute() throws Exception {
    EventEnvelope<InvoiceDisputedV1> event =
        EventEnvelope.create(
            InvoiceDisputedV1.TYPE, UUID.randomUUID(), "it", Instant.now(), disputed("ACH01"));
    String json = serializer.write(event);

    kafkaTemplate.send(Topics.INVOICE_DISPUTED, event.invoiceId().toString(), json).get();
    kafkaTemplate.send(Topics.INVOICE_DISPUTED, event.invoiceId().toString(), json).get();

    await().atMost(Duration.ofSeconds(30)).until(() -> smtp.getReceivedMessages().length >= 1);
    Thread.sleep(2_000);
    assertThat(smtp.getReceivedMessages()).hasSize(1);
    assertThat(smtp.getReceivedMessages()[0].getAllRecipients()[0].toString())
        .isEqualTo("acheteur.emballages@demo.invalid");
  }
}
