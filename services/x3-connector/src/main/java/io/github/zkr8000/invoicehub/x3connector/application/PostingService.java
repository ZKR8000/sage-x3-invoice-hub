package io.github.zkr8000.invoicehub.x3connector.application;

import io.github.zkr8000.invoicehub.contracts.InvoiceMatchedV1;
import io.github.zkr8000.invoicehub.contracts.InvoiceSnapshot;
import io.github.zkr8000.invoicehub.contracts.PurchaseOrderView;
import io.github.zkr8000.invoicehub.x3connector.application.port.in.FindPostingUseCase;
import io.github.zkr8000.invoicehub.x3connector.application.port.in.FindPurchaseOrderUseCase;
import io.github.zkr8000.invoicehub.x3connector.application.port.in.PostInvoiceUseCase;
import io.github.zkr8000.invoicehub.x3connector.application.port.out.PostingEventPublisher;
import io.github.zkr8000.invoicehub.x3connector.application.port.out.PostingRepository;
import io.github.zkr8000.invoicehub.x3connector.application.port.out.SageX3Gateway;
import io.github.zkr8000.invoicehub.x3connector.domain.Posting;
import io.github.zkr8000.invoicehub.x3connector.domain.PurchaseInvoiceDraft;
import io.github.zkr8000.invoicehub.x3connector.domain.TaxCodeTable;
import io.github.zkr8000.invoicehub.x3connector.domain.UnmappedVatRateException;
import java.time.Clock;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

/**
 * Hands matched invoices to Sage X3 and answers purchase order queries.
 *
 * <p>Posting is idempotent at two levels: the local record stops a second attempt once the outcome
 * is known, and the lookup by supplier reference in Sage X3 covers a crash between the creation in
 * Sage X3 and the local commit.
 */
public class PostingService
    implements PostInvoiceUseCase, FindPostingUseCase, FindPurchaseOrderUseCase {

  private static final Logger log = LoggerFactory.getLogger(PostingService.class);

  private final SageX3Gateway sageX3;
  private final PostingRepository postings;
  private final PostingEventPublisher publisher;
  private final TaxCodeTable taxCodes;
  private final Clock clock;

  public PostingService(
      SageX3Gateway sageX3,
      PostingRepository postings,
      PostingEventPublisher publisher,
      TaxCodeTable taxCodes,
      Clock clock) {
    this.sageX3 = sageX3;
    this.postings = postings;
    this.publisher = publisher;
    this.taxCodes = taxCodes;
    this.clock = clock;
  }

  @Override
  @Transactional
  public Posting post(UUID invoiceId, InvoiceMatchedV1 matched) {
    Optional<Posting> known = postings.find(invoiceId);
    if (known.isPresent()) {
      log.info("Invoice {} already handed to Sage X3 ({})", invoiceId, known.get().status());
      return known.get();
    }
    InvoiceSnapshot invoice = matched.invoice();
    Posting posting;
    try {
      PurchaseInvoiceDraft draft = draftOf(matched);
      String number =
          sageX3
              .findPurchaseInvoice(draft.supplierCode(), draft.supplierInvoiceNumber())
              .orElseGet(() -> sageX3.createPurchaseInvoice(draft));
      posting =
          Posting.posted(
              invoiceId,
              invoice.supplierSiren(),
              invoice.invoiceNumber(),
              matched.supplierCode(),
              matched.buyerCode(),
              number,
              clock.instant());
      postings.add(posting);
      publisher.posted(posting);
      log.info("Invoice {} posted in Sage X3 as {}", invoiceId, number);
    } catch (X3RejectedException e) {
      posting = rejected(invoiceId, matched, "REFUSED_BY_SAGE_X3", e.x3Message());
    } catch (UnmappedVatRateException e) {
      posting = rejected(invoiceId, matched, "UNMAPPED_VAT_RATE", e.getMessage());
    }
    return posting;
  }

  @Override
  @Transactional(readOnly = true)
  public Posting find(UUID invoiceId) {
    return postings.find(invoiceId).orElseThrow(() -> new PostingNotFoundException(invoiceId));
  }

  @Override
  public PurchaseOrderView find(String orderNumber) {
    return sageX3
        .findPurchaseOrder(orderNumber)
        .orElseThrow(() -> new PurchaseOrderNotFoundException(orderNumber));
  }

  private Posting rejected(
      UUID invoiceId, InvoiceMatchedV1 matched, String reason, String message) {
    Posting posting =
        Posting.rejected(
            invoiceId,
            matched.invoice().supplierSiren(),
            matched.invoice().invoiceNumber(),
            matched.supplierCode(),
            matched.buyerCode(),
            reason,
            message,
            clock.instant());
    postings.add(posting);
    publisher.rejected(posting);
    log.warn("Invoice {} not posted: {} {}", invoiceId, reason, message);
    return posting;
  }

  private PurchaseInvoiceDraft draftOf(InvoiceMatchedV1 matched) {
    InvoiceSnapshot invoice = matched.invoice();
    return new PurchaseInvoiceDraft(
        matched.supplierCode(),
        invoice.invoiceNumber(),
        invoice.issueDate(),
        invoice.dueDate(),
        invoice.currency(),
        invoice.totalExclVat(),
        invoice.totalInclVat(),
        invoice.lines().stream()
            .map(line ->
                new PurchaseInvoiceDraft.Line(
                    line.itemCode(),
                    line.quantity(),
                    line.unitNetPrice(),
                    taxCodes.codeFor(line.vatRate()),
                    line.orderNumber(),
                    line.orderLineNumber()))
            .toList());
  }
}
