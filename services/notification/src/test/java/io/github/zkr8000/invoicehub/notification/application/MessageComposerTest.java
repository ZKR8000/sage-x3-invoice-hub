package io.github.zkr8000.invoicehub.notification.application;

import static io.github.zkr8000.invoicehub.notification.NotificationFixtures.disputed;
import static io.github.zkr8000.invoicehub.notification.NotificationFixtures.postingFailed;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class MessageComposerTest {

  private static final UUID ID = UUID.fromString("0b6f9a4e-2d0e-4c55-8f3b-1c9a7e5d2f41");

  private final MessageComposer composer = new MessageComposer();

  @Test
  void explainsAPriceDisputeInFrench() {
    var message = composer.dispute(ID, disputed("ACH01"), null);

    assertThat(message.subject()).isEqualTo("Facture FA-2026-0042 en litige, décision attendue");
    assertThat(message.body())
        .contains("Ligne 1 : prix 1,30 au lieu de 1,25 (écart 4,00 %)")
        .contains(ID.toString());
  }

  @Test
  void quotesTheRefusalOfSageX3() {
    var message = composer.postingRefused(ID, postingFailed());

    assertThat(message.subject()).isEqualTo("Facture FA-2026-0042 refusée par Sage X3");
    assertThat(message.body()).contains("Date hors période comptable ouverte : 2025-12-20");
  }
}
