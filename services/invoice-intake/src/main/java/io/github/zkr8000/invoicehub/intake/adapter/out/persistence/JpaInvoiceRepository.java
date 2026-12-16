package io.github.zkr8000.invoicehub.intake.adapter.out.persistence;

import io.github.zkr8000.invoicehub.intake.application.port.out.InvoiceRepository;
import io.github.zkr8000.invoicehub.intake.domain.Invoice;
import io.github.zkr8000.invoicehub.intake.domain.InvoiceContent;
import io.github.zkr8000.invoicehub.intake.domain.InvoiceId;
import io.github.zkr8000.invoicehub.intake.domain.InvoiceLine;
import io.github.zkr8000.invoicehub.intake.domain.InvoiceStatus;
import io.github.zkr8000.invoicehub.intake.domain.ValidationError;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaInvoiceRepository implements InvoiceRepository {

  private final SpringDataInvoiceRepository jpa;

  JpaInvoiceRepository(SpringDataInvoiceRepository jpa) {
    this.jpa = jpa;
  }

  @Override
  public void save(Invoice invoice) {
    jpa.save(toEntity(invoice));
  }

  @Override
  public Optional<Invoice> findById(InvoiceId id) {
    return jpa.findById(id.value()).map(JpaInvoiceRepository::toDomain);
  }

  @Override
  public boolean existsReceived(String supplierSiren, String invoiceNumber) {
    return jpa.existsBySupplierSirenAndInvoiceNumberAndStatus(
        supplierSiren, invoiceNumber, InvoiceStatus.RECEIVED);
  }

  private static InvoiceJpaEntity toEntity(Invoice invoice) {
    InvoiceContent c = invoice.content();
    var e = new InvoiceJpaEntity();
    e.id = invoice.id().value();
    e.supplierSiren = c.supplierSiren();
    e.supplierName = c.supplierName();
    e.buyerSiren = c.buyerSiren();
    e.invoiceNumber = c.invoiceNumber();
    e.issueDate = c.issueDate();
    e.dueDate = c.dueDate();
    e.currency = c.currency();
    e.totalExclVat = c.totalExclVat();
    e.totalVat = c.totalVat();
    e.totalInclVat = c.totalInclVat();
    e.status = invoice.status();
    e.receivedAt = invoice.receivedAt();
    for (InvoiceLine l : c.lines()) {
      var line = new InvoiceLineEmbeddable();
      line.lineNumber = l.lineNumber();
      line.itemCode = l.itemCode();
      line.description = l.description();
      line.quantity = l.quantity();
      line.unitNetPrice = l.unitNetPrice();
      line.lineNetAmount = l.lineNetAmount();
      line.vatRate = l.vatRate();
      line.orderNumber = l.orderNumber();
      line.orderLineNumber = l.orderLineNumber();
      e.lines.add(line);
    }
    for (ValidationError r : invoice.rejectionReasons()) {
      var reason = new RejectionReasonEmbeddable();
      reason.code = r.code();
      reason.field = r.field();
      reason.message = r.message();
      e.rejectionReasons.add(reason);
    }
    return e;
  }

  private static Invoice toDomain(InvoiceJpaEntity e) {
    var content =
        new InvoiceContent(
            e.supplierSiren,
            e.supplierName,
            e.buyerSiren,
            e.invoiceNumber,
            e.issueDate,
            e.dueDate,
            e.currency,
            e.totalExclVat,
            e.totalVat,
            e.totalInclVat,
            e.lines.stream()
                .map(l ->
                    new InvoiceLine(
                        l.lineNumber,
                        l.itemCode,
                        l.description,
                        l.quantity,
                        l.unitNetPrice,
                        l.lineNetAmount,
                        l.vatRate,
                        l.orderNumber,
                        l.orderLineNumber))
                .toList());
    return Invoice.restore(
        new InvoiceId(e.id),
        content,
        e.status,
        e.rejectionReasons.stream()
            .map(r -> new ValidationError(r.code, r.field, r.message))
            .toList(),
        e.receivedAt);
  }
}
