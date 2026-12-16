package io.github.zkr8000.invoicehub.intake.application;

import static io.github.zkr8000.invoicehub.intake.InvoiceFixtures.validContent;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.zkr8000.invoicehub.intake.application.port.out.InvoiceEventPublisher;
import io.github.zkr8000.invoicehub.intake.application.port.out.InvoiceRepository;
import io.github.zkr8000.invoicehub.intake.domain.Invoice;
import io.github.zkr8000.invoicehub.intake.domain.InvoiceContent;
import io.github.zkr8000.invoicehub.intake.domain.InvoiceId;
import io.github.zkr8000.invoicehub.intake.domain.InvoiceStatus;
import io.github.zkr8000.invoicehub.intake.domain.InvoiceValidator;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class InvoiceIntakeServiceTest {

  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-16T09:00:00Z"), ZoneOffset.UTC);

  private final InMemoryInvoiceRepository repository = new InMemoryInvoiceRepository();
  private final RecordingPublisher publisher = new RecordingPublisher();

  @Test
  void storesAndAnnouncesAConsistentInvoice() {
    var service = serviceReading(validContent());

    Invoice invoice = service.receive(new byte[] {1});

    assertThat(invoice.status()).isEqualTo(InvoiceStatus.RECEIVED);
    assertThat(invoice.receivedAt()).isEqualTo(CLOCK.instant());
    assertThat(repository.findById(invoice.id())).contains(invoice);
    assertThat(publisher.published).containsExactly(invoice);
  }

  @Test
  void storesAnInconsistentInvoiceAsRejectedWithoutAnnouncingIt() {
    InvoiceContent wrongVat = withVat(validContent(), "40.00");
    var service = serviceReading(wrongVat);

    Invoice invoice = service.receive(new byte[] {1});

    assertThat(invoice.status()).isEqualTo(InvoiceStatus.REJECTED);
    assertThat(invoice.rejectionReasons()).isNotEmpty();
    assertThat(repository.findById(invoice.id())).isPresent();
    assertThat(publisher.published).isEmpty();
  }

  @Test
  void refusesAnInvoiceAlreadyReceivedFromTheSameSupplier() {
    var service = serviceReading(validContent());
    service.receive(new byte[] {1});

    assertThatThrownBy(() -> service.receive(new byte[] {1}))
        .isInstanceOf(DuplicateInvoiceException.class)
        .hasMessageContaining("FA-2026-0042");
    assertThat(repository.invoices).hasSize(1);
    assertThat(publisher.published).hasSize(1);
  }

  @Test
  void acceptsTheSameNumberAgainAfterARejection() {
    var rejectingService = serviceReading(withVat(validContent(), "40.00"));
    rejectingService.receive(new byte[] {1});

    Invoice second = serviceReading(validContent()).receive(new byte[] {1});

    assertThat(second.status()).isEqualTo(InvoiceStatus.RECEIVED);
  }

  @Test
  void findsAStoredInvoiceOrSaysItDoesNotExist() {
    var service = serviceReading(validContent());
    Invoice invoice = service.receive(new byte[] {1});

    assertThat(service.find(invoice.id())).isEqualTo(invoice);
    assertThatThrownBy(() -> service.find(InvoiceId.newId()))
        .isInstanceOf(InvoiceNotFoundException.class);
  }

  private InvoiceIntakeService serviceReading(InvoiceContent content) {
    return new InvoiceIntakeService(
        document -> content, repository, publisher, new InvoiceValidator(), CLOCK);
  }

  private static InvoiceContent withVat(InvoiceContent c, String vat) {
    return new InvoiceContent(
        c.supplierSiren(),
        c.supplierName(),
        c.buyerSiren(),
        c.invoiceNumber(),
        c.issueDate(),
        c.dueDate(),
        c.currency(),
        c.totalExclVat(),
        new java.math.BigDecimal(vat),
        c.totalInclVat(),
        c.lines());
  }

  private static final class InMemoryInvoiceRepository implements InvoiceRepository {
    private final Map<InvoiceId, Invoice> invoices = new HashMap<>();

    @Override
    public void save(Invoice invoice) {
      invoices.put(invoice.id(), invoice);
    }

    @Override
    public Optional<Invoice> findById(InvoiceId id) {
      return Optional.ofNullable(invoices.get(id));
    }

    @Override
    public boolean existsReceived(String supplierSiren, String invoiceNumber) {
      return invoices.values().stream()
          .anyMatch(i ->
              i.isReceived()
                  && i.content().supplierSiren().equals(supplierSiren)
                  && i.content().invoiceNumber().equals(invoiceNumber));
    }
  }

  private static final class RecordingPublisher implements InvoiceEventPublisher {
    private final List<Invoice> published = new ArrayList<>();

    @Override
    public void invoiceReceived(Invoice invoice) {
      published.add(invoice);
    }
  }
}
