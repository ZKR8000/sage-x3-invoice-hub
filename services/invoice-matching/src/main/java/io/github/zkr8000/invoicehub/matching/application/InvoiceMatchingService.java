package io.github.zkr8000.invoicehub.matching.application;

import io.github.zkr8000.invoicehub.contracts.InvoiceSnapshot;
import io.github.zkr8000.invoicehub.matching.application.port.in.DecideDisputeUseCase;
import io.github.zkr8000.invoicehub.matching.application.port.in.FindMatchUseCase;
import io.github.zkr8000.invoicehub.matching.application.port.in.MatchInvoiceUseCase;
import io.github.zkr8000.invoicehub.matching.application.port.in.RecordPostingUseCase;
import io.github.zkr8000.invoicehub.matching.application.port.out.InvoiceMatchRepository;
import io.github.zkr8000.invoicehub.matching.application.port.out.MatchEventPublisher;
import io.github.zkr8000.invoicehub.matching.application.port.out.PurchaseOrderProvider;
import io.github.zkr8000.invoicehub.matching.domain.BuyerDecision;
import io.github.zkr8000.invoicehub.matching.domain.InvoiceMatch;
import io.github.zkr8000.invoicehub.matching.domain.MatchOutcome;
import io.github.zkr8000.invoicehub.matching.domain.SupplierInvoice;
import io.github.zkr8000.invoicehub.matching.domain.ThreeWayMatcher;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

public class InvoiceMatchingService
    implements MatchInvoiceUseCase, DecideDisputeUseCase, RecordPostingUseCase, FindMatchUseCase {

  private static final Logger log = LoggerFactory.getLogger(InvoiceMatchingService.class);

  private final ThreeWayMatcher matcher;
  private final PurchaseOrderProvider purchaseOrders;
  private final InvoiceMatchRepository repository;
  private final MatchEventPublisher publisher;
  private final Clock clock;

  public InvoiceMatchingService(
      ThreeWayMatcher matcher,
      PurchaseOrderProvider purchaseOrders,
      InvoiceMatchRepository repository,
      MatchEventPublisher publisher,
      Clock clock) {
    this.matcher = matcher;
    this.purchaseOrders = purchaseOrders;
    this.repository = repository;
    this.publisher = publisher;
    this.clock = clock;
  }

  @Override
  @Transactional
  public InvoiceMatch match(UUID invoiceId, InvoiceSnapshot invoice) {
    var existing = repository.find(invoiceId);
    if (existing.isPresent()) {
      log.info("Invoice {} already matched, status {}", invoiceId, existing.get().status());
      return existing.get();
    }
    SupplierInvoice toMatch = toSupplierInvoice(invoiceId, invoice);
    MatchOutcome outcome = matcher.match(toMatch, purchaseOrders::find);
    InvoiceMatch match = InvoiceMatch.of(toMatch, outcome, clock.instant());
    repository.add(match, invoice);
    if (outcome.isMatched()) {
      publisher.matched(match, invoice);
    } else {
      publisher.disputed(match);
    }
    log.info(
        "Invoice {} {} with {} discrepancies",
        invoiceId,
        match.status(),
        match.discrepancies().size());
    return match;
  }

  @Override
  @Transactional
  public InvoiceMatch decide(UUID invoiceId, BuyerDecision decision, Actor actor, String comment) {
    InvoiceMatch match = find(invoiceId);
    if (!actor.administrator() && !Objects.equals(actor.buyerCode(), match.buyerCode())) {
      throw new NotYourInvoiceException(actor.username(), match.buyerCode());
    }
    match.decide(decision, actor.username(), comment, clock.instant());
    repository.update(match);
    if (decision == BuyerDecision.ACCEPT) {
      InvoiceSnapshot invoice =
          repository
              .findInvoice(invoiceId)
              .orElseThrow(
                  () -> new IllegalStateException("Invoice of match " + invoiceId + " lost"));
      publisher.matched(match, invoice);
    }
    return match;
  }

  @Override
  @Transactional
  public void posted(UUID invoiceId, String x3DocumentNumber) {
    repository
        .find(invoiceId)
        .ifPresentOrElse(
            match -> {
              match.markPosted(x3DocumentNumber);
              repository.update(match);
            },
            () -> log.warn("Posting confirmed for unknown invoice {}", invoiceId));
  }

  @Override
  @Transactional(readOnly = true)
  public InvoiceMatch find(UUID invoiceId) {
    return repository.find(invoiceId).orElseThrow(() -> new MatchNotFoundException(invoiceId));
  }

  private static SupplierInvoice toSupplierInvoice(UUID invoiceId, InvoiceSnapshot invoice) {
    return new SupplierInvoice(
        invoiceId,
        invoice.supplierSiren(),
        invoice.invoiceNumber(),
        invoice.lines().stream()
            .map(l ->
                new SupplierInvoice.Line(
                    l.lineNumber(),
                    l.quantity(),
                    l.unitNetPrice(),
                    l.orderNumber(),
                    l.orderLineNumber()))
            .toList());
  }
}
