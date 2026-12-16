package io.github.zkr8000.invoicehub.intake.application;

import io.github.zkr8000.invoicehub.intake.application.port.in.FindInvoiceUseCase;
import io.github.zkr8000.invoicehub.intake.application.port.in.ReceiveInvoiceUseCase;
import io.github.zkr8000.invoicehub.intake.application.port.out.InvoiceDocumentParser;
import io.github.zkr8000.invoicehub.intake.application.port.out.InvoiceEventPublisher;
import io.github.zkr8000.invoicehub.intake.application.port.out.InvoiceRepository;
import io.github.zkr8000.invoicehub.intake.domain.Invoice;
import io.github.zkr8000.invoicehub.intake.domain.InvoiceContent;
import io.github.zkr8000.invoicehub.intake.domain.InvoiceId;
import io.github.zkr8000.invoicehub.intake.domain.InvoiceValidator;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.transaction.annotation.Transactional;

/** Receives invoices: read, refuse duplicates, check, store, announce. */
public class InvoiceIntakeService implements ReceiveInvoiceUseCase, FindInvoiceUseCase {

  private final InvoiceDocumentParser parser;
  private final InvoiceRepository repository;
  private final InvoiceEventPublisher publisher;
  private final InvoiceValidator validator;
  private final Clock clock;

  public InvoiceIntakeService(
      InvoiceDocumentParser parser,
      InvoiceRepository repository,
      InvoiceEventPublisher publisher,
      InvoiceValidator validator,
      Clock clock) {
    this.parser = parser;
    this.repository = repository;
    this.publisher = publisher;
    this.validator = validator;
    this.clock = clock;
  }

  @Override
  @Transactional
  public Invoice receive(byte[] document) {
    InvoiceContent content = parser.parse(document);
    if (content.supplierSiren() != null
        && content.invoiceNumber() != null
        && repository.existsReceived(content.supplierSiren(), content.invoiceNumber())) {
      throw new DuplicateInvoiceException(content.supplierSiren(), content.invoiceNumber());
    }
    Invoice invoice =
        Invoice.receive(
            InvoiceId.newId(), content, validator, clock.instant(), LocalDate.now(clock));
    repository.save(invoice);
    if (invoice.isReceived()) {
      publisher.invoiceReceived(invoice);
    }
    return invoice;
  }

  @Override
  @Transactional(readOnly = true)
  public Invoice find(InvoiceId id) {
    return repository.findById(id).orElseThrow(() -> new InvoiceNotFoundException(id));
  }
}
