package io.github.zkr8000.invoicehub.matching.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class InvoiceMatchTest {

  private static final Instant NOW = Instant.parse("2026-12-16T10:00:00Z");

  @Test
  void aBuyerCanAcceptADisputeWhichThenCanBePosted() {
    InvoiceMatch match = disputed();

    match.decide(BuyerDecision.ACCEPT, "c.fabre", "Price agreed by phone", NOW);
    match.markPosted("FAF-000123");

    assertThat(match.status()).isEqualTo(MatchStatus.POSTED);
    assertThat(match.decidedBy()).isEqualTo("c.fabre");
    assertThat(match.x3DocumentNumber()).isEqualTo("FAF-000123");
  }

  @Test
  void aRejectedInvoiceCannotBePosted() {
    InvoiceMatch match = disputed();
    match.decide(BuyerDecision.REJECT, "c.fabre", null, NOW);

    assertThatThrownBy(() -> match.markPosted("FAF-1"))
        .isInstanceOf(IllegalTransitionException.class);
  }

  @Test
  void onlyADisputedInvoiceCanBeDecided() {
    InvoiceMatch matched =
        InvoiceMatch.of(invoice(), new MatchOutcome(List.of(), List.of(), "F0001", "ACH01"), NOW);

    assertThatThrownBy(() -> matched.decide(BuyerDecision.ACCEPT, "c.fabre", null, NOW))
        .isInstanceOf(IllegalTransitionException.class)
        .hasMessageContaining("MATCHED");
  }

  @Test
  void aSecondPostingConfirmationChangesNothing() {
    InvoiceMatch matched =
        InvoiceMatch.of(invoice(), new MatchOutcome(List.of(), List.of(), "F0001", "ACH01"), NOW);
    matched.markPosted("FAF-1");
    matched.markPosted("FAF-2");

    assertThat(matched.x3DocumentNumber()).isEqualTo("FAF-1");
  }

  private static InvoiceMatch disputed() {
    var discrepancy =
        new Discrepancy(
            1,
            DiscrepancyKind.PRICE_ABOVE_TOLERANCE,
            BigDecimal.ONE,
            BigDecimal.TEN,
            new BigDecimal("900"),
            "too expensive");
    return InvoiceMatch.of(
        invoice(), new MatchOutcome(List.of(discrepancy), List.of(), "F0001", "ACH01"), NOW);
  }

  private static SupplierInvoice invoice() {
    return new SupplierInvoice(UUID.randomUUID(), "123456782", "FA-1", List.of());
  }
}
