package io.github.zkr8000.invoicehub.notification;

import io.github.zkr8000.invoicehub.contracts.InvoiceDisputedV1;
import io.github.zkr8000.invoicehub.contracts.InvoiceDisputedV1.Discrepancy;
import io.github.zkr8000.invoicehub.contracts.InvoiceDisputedV1.DiscrepancyKind;
import io.github.zkr8000.invoicehub.contracts.InvoicePostingFailedV1;
import java.math.BigDecimal;
import java.util.List;

public final class NotificationFixtures {

  private NotificationFixtures() {}

  public static InvoiceDisputedV1 disputed(String buyerCode) {
    return new InvoiceDisputedV1(
        "123456782",
        "FA-2026-0042",
        buyerCode,
        List.of(
            new Discrepancy(
                1,
                DiscrepancyKind.PRICE_ABOVE_TOLERANCE,
                new BigDecimal("1.25"),
                new BigDecimal("1.30"),
                new BigDecimal("4.00"),
                "Price above tolerance")));
  }

  public static InvoicePostingFailedV1 postingFailed() {
    return new InvoicePostingFailedV1(
        "123456782",
        "FA-2026-0042",
        "ACH01",
        "REFUSED_BY_SAGE_X3",
        "Date hors période comptable ouverte : 2025-12-20");
  }
}
