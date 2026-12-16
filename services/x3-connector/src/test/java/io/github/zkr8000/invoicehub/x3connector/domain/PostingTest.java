package io.github.zkr8000.invoicehub.x3connector.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PostingTest {

  private static final Instant NOW = Instant.parse("2026-12-16T10:00:00Z");

  @Test
  void aPostedInvoiceHasItsSageX3Number() {
    assertThatThrownBy(() ->
            Posting.posted(UUID.randomUUID(), "123456782", "FA-1", "F0001", "ACH01", " ", NOW))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void aRejectionKeepsTheReasonAndTheSageX3Message() {
    Posting posting =
        Posting.rejected(
            UUID.randomUUID(),
            "123456782",
            "FA-1",
            "F0001",
            "ACH01",
            "REFUSED_BY_SAGE_X3",
            "Période comptable fermée",
            NOW);

    assertThat(posting.status()).isEqualTo(PostingStatus.REJECTED);
    assertThat(posting.x3DocumentNumber()).isNull();
    assertThat(posting.x3Message()).isEqualTo("Période comptable fermée");
  }
}
