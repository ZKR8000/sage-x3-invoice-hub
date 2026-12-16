package io.github.zkr8000.invoicehub.intake.config;

import io.github.zkr8000.invoicehub.intake.adapter.out.messaging.OutboxInvoiceEventPublisher;
import io.github.zkr8000.invoicehub.intake.adapter.out.parser.UblInvoiceParser;
import io.github.zkr8000.invoicehub.intake.application.InvoiceIntakeService;
import io.github.zkr8000.invoicehub.intake.application.port.out.InvoiceDocumentParser;
import io.github.zkr8000.invoicehub.intake.application.port.out.InvoiceEventPublisher;
import io.github.zkr8000.invoicehub.intake.application.port.out.InvoiceRepository;
import io.github.zkr8000.invoicehub.intake.domain.InvoiceValidator;
import io.github.zkr8000.invoicehub.messaging.OutboxWriter;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Wires the use cases to their adapters. The application layer itself has no Spring wiring. */
@Configuration(proxyBeanMethods = false)
class IntakeConfiguration {

  @Bean
  InvoiceValidator invoiceValidator() {
    return new InvoiceValidator();
  }

  @Bean
  InvoiceDocumentParser invoiceDocumentParser() {
    return new UblInvoiceParser();
  }

  @Bean
  InvoiceEventPublisher invoiceEventPublisher(OutboxWriter outbox, Clock clock) {
    return new OutboxInvoiceEventPublisher(outbox, clock);
  }

  @Bean
  InvoiceIntakeService invoiceIntakeService(
      InvoiceDocumentParser parser,
      InvoiceRepository repository,
      InvoiceEventPublisher publisher,
      InvoiceValidator validator,
      Clock clock) {
    return new InvoiceIntakeService(parser, repository, publisher, validator, clock);
  }
}
