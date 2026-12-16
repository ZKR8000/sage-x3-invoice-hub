package io.github.zkr8000.invoicehub.intake;

import static io.github.zkr8000.invoicehub.intake.InvoiceFixtures.resource;
import static io.github.zkr8000.invoicehub.testsupport.KafkaTopicReader.read;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.zkr8000.invoicehub.contracts.InvoiceReceivedV1;
import io.github.zkr8000.invoicehub.contracts.Topics;
import io.github.zkr8000.invoicehub.messaging.EventSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Whole service against real PostgreSQL and Kafka: an uploaded invoice is stored, then published by
 * the outbox relay; the same invoice sent again is refused. Needs Docker (runs in CI).
 */
@SpringBootTest(properties = "invoicehub.messaging.outbox.relay-interval=PT0.2S")
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class InvoiceIntakeIT {

  @Container @ServiceConnection
  static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

  @Container @ServiceConnection
  static final KafkaContainer kafka = new KafkaContainer("apache/kafka:4.1.1");

  @Autowired private MockMvc mvc;
  @Autowired private EventSerializer serializer;

  @Test
  void anUploadedInvoiceIsPublishedOnceAndADuplicateIsRefused() throws Exception {
    byte[] document = resource("invoices/valid-invoice.xml");

    mvc.perform(
            post("/api/v1/invoices")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_AP_CLERK")))
                .contentType(MediaType.APPLICATION_XML)
                .content(document))
        .andExpect(status().isAccepted());

    var received = read(kafka.getBootstrapServers(), Topics.INVOICE_RECEIVED, 1).getFirst();
    var event = serializer.read(received, InvoiceReceivedV1.class);
    assertThat(event.payload().invoice().invoiceNumber()).isEqualTo("FA-2026-0042");
    assertThat(event.payload().invoice().lines()).hasSize(2);

    mvc.perform(
            post("/api/v1/invoices")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_AP_CLERK")))
                .contentType(MediaType.APPLICATION_XML)
                .content(document))
        .andExpect(status().isConflict());
  }
}
