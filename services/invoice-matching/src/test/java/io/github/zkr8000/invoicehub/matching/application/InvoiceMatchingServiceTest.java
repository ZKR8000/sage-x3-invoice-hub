package io.github.zkr8000.invoicehub.matching.application;

import static io.github.zkr8000.invoicehub.matching.MatchingFixtures.invoice;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.zkr8000.invoicehub.contracts.InvoiceSnapshot;
import io.github.zkr8000.invoicehub.kernel.Percentage;
import io.github.zkr8000.invoicehub.matching.application.port.in.DecideDisputeUseCase.Actor;
import io.github.zkr8000.invoicehub.matching.application.port.out.InvoiceMatchRepository;
import io.github.zkr8000.invoicehub.matching.application.port.out.MatchEventPublisher;
import io.github.zkr8000.invoicehub.matching.domain.BuyerDecision;
import io.github.zkr8000.invoicehub.matching.domain.InvoiceMatch;
import io.github.zkr8000.invoicehub.matching.domain.MatchStatus;
import io.github.zkr8000.invoicehub.matching.domain.MatchingPolicy;
import io.github.zkr8000.invoicehub.matching.domain.OrderLine;
import io.github.zkr8000.invoicehub.matching.domain.PurchaseOrder;
import io.github.zkr8000.invoicehub.matching.domain.ThreeWayMatcher;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class InvoiceMatchingServiceTest {

  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-16T10:00:00Z"), ZoneOffset.UTC);
  private static final PurchaseOrder ORDER =
      new PurchaseOrder(
          "CF26000123",
          "123456782",
          "F0001",
          "ACH01",
          List.of(
              new OrderLine(1000, "EMB-0001", dec("1.25"), dec("100"), dec("100"), dec("0")),
              new OrderLine(2000, "ETQ-0003", dec("0.035"), dec("2000"), dec("2000"), dec("0"))));

  private final InMemoryRepository repository = new InMemoryRepository();
  private final RecordingPublisher publisher = new RecordingPublisher();
  private final InvoiceMatchingService service =
      new InvoiceMatchingService(
          new ThreeWayMatcher(new MatchingPolicy(Percentage.of("2"))),
          number -> number.equals(ORDER.orderNumber()) ? Optional.of(ORDER) : Optional.empty(),
          repository,
          publisher,
          CLOCK);

  @Test
  void announcesAMatchedInvoiceWithTheSupplierCode() {
    UUID id = UUID.randomUUID();

    InvoiceMatch match = service.match(id, invoice("1.25"));

    assertThat(match.status()).isEqualTo(MatchStatus.MATCHED);
    assertThat(match.supplierCode()).isEqualTo("F0001");
    assertThat(publisher.matched).containsExactly(id);
    assertThat(publisher.disputed).isEmpty();
  }

  @Test
  void announcesADisputeForAPriceAboveTolerance() {
    UUID id = UUID.randomUUID();

    InvoiceMatch match = service.match(id, invoice("1.30"));

    assertThat(match.status()).isEqualTo(MatchStatus.DISPUTED);
    assertThat(match.buyerCode()).isEqualTo("ACH01");
    assertThat(publisher.disputed).containsExactly(id);
  }

  @Test
  void matchingTheSameInvoiceAgainChangesNothing() {
    UUID id = UUID.randomUUID();
    service.match(id, invoice("1.25"));

    service.match(id, invoice("9.99"));

    assertThat(service.find(id).status()).isEqualTo(MatchStatus.MATCHED);
    assertThat(publisher.matched).hasSize(1);
  }

  @Test
  void theBuyerOfTheOrderCanAcceptADisputeWhichIsThenHandedOverForPosting() {
    UUID id = UUID.randomUUID();
    service.match(id, invoice("1.30"));

    InvoiceMatch match =
        service.decide(id, BuyerDecision.ACCEPT, new Actor("c.fabre", "ACH01", false), "ok");

    assertThat(match.status()).isEqualTo(MatchStatus.ACCEPTED_BY_BUYER);
    assertThat(publisher.matched).containsExactly(id);
  }

  @Test
  void anotherBuyerCannotDecideButAnAdministratorCan() {
    UUID id = UUID.randomUUID();
    service.match(id, invoice("1.30"));

    assertThatThrownBy(() ->
            service.decide(id, BuyerDecision.ACCEPT, new Actor("m.haddad", "ACH02", false), null))
        .isInstanceOf(NotYourInvoiceException.class);

    InvoiceMatch match =
        service.decide(id, BuyerDecision.REJECT, new Actor("admin", null, true), "duplicate");
    assertThat(match.status()).isEqualTo(MatchStatus.REJECTED_BY_BUYER);
    assertThat(publisher.matched).isEmpty();
  }

  @Test
  void recordsThePostingConfirmedBySageX3() {
    UUID id = UUID.randomUUID();
    service.match(id, invoice("1.25"));

    service.posted(id, "FAF2612-000001");

    assertThat(service.find(id).status()).isEqualTo(MatchStatus.POSTED);
    assertThat(service.find(id).x3DocumentNumber()).isEqualTo("FAF2612-000001");
  }

  private static BigDecimal dec(String value) {
    return new BigDecimal(value);
  }

  private static final class InMemoryRepository implements InvoiceMatchRepository {
    private final Map<UUID, InvoiceMatch> matches = new HashMap<>();
    private final Map<UUID, InvoiceSnapshot> invoices = new HashMap<>();

    @Override
    public void add(InvoiceMatch match, InvoiceSnapshot invoice) {
      matches.put(match.invoiceId(), match);
      invoices.put(match.invoiceId(), invoice);
    }

    @Override
    public void update(InvoiceMatch match) {
      matches.put(match.invoiceId(), match);
    }

    @Override
    public Optional<InvoiceMatch> find(UUID invoiceId) {
      return Optional.ofNullable(matches.get(invoiceId));
    }

    @Override
    public Optional<InvoiceSnapshot> findInvoice(UUID invoiceId) {
      return Optional.ofNullable(invoices.get(invoiceId));
    }
  }

  private static final class RecordingPublisher implements MatchEventPublisher {
    private final List<UUID> matched = new ArrayList<>();
    private final List<UUID> disputed = new ArrayList<>();

    @Override
    public void matched(InvoiceMatch match, InvoiceSnapshot invoice) {
      matched.add(match.invoiceId());
    }

    @Override
    public void disputed(InvoiceMatch match) {
      disputed.add(match.invoiceId());
    }
  }
}
