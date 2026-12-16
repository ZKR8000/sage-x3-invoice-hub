package io.github.zkr8000.invoicehub.x3connector.application;

import static io.github.zkr8000.invoicehub.x3connector.X3ConnectorFixtures.matched;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.zkr8000.invoicehub.contracts.PurchaseOrderView;
import io.github.zkr8000.invoicehub.x3connector.application.port.out.PostingEventPublisher;
import io.github.zkr8000.invoicehub.x3connector.application.port.out.PostingRepository;
import io.github.zkr8000.invoicehub.x3connector.application.port.out.SageX3Gateway;
import io.github.zkr8000.invoicehub.x3connector.domain.Posting;
import io.github.zkr8000.invoicehub.x3connector.domain.PostingStatus;
import io.github.zkr8000.invoicehub.x3connector.domain.PurchaseInvoiceDraft;
import io.github.zkr8000.invoicehub.x3connector.domain.TaxCodeTable;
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

class PostingServiceTest {

  private final FakeSageX3 sageX3 = new FakeSageX3();
  private final InMemoryPostings postings = new InMemoryPostings();
  private final RecordingPublisher publisher = new RecordingPublisher();
  private final PostingService service =
      new PostingService(
          sageX3,
          postings,
          publisher,
          new TaxCodeTable(Map.of(new BigDecimal("20"), "NOR")),
          Clock.fixed(Instant.parse("2026-12-16T10:00:00Z"), ZoneOffset.UTC));

  @Test
  void createsThePurchaseInvoiceWithTheTaxCodesOfTheFolder() {
    UUID id = UUID.randomUUID();

    Posting posting = service.post(id, matched("20"));

    assertThat(posting.status()).isEqualTo(PostingStatus.POSTED);
    assertThat(posting.x3DocumentNumber()).isEqualTo("FAF2612-000001");
    assertThat(sageX3.created)
        .singleElement()
        .satisfies(draft -> {
          assertThat(draft.supplierCode()).isEqualTo("F0001");
          assertThat(draft.supplierInvoiceNumber()).isEqualTo("FA-2026-0042");
          assertThat(draft.lines())
              .extracting(PurchaseInvoiceDraft.Line::taxCode)
              .containsOnly("NOR");
          assertThat(draft.lines())
              .extracting(PurchaseInvoiceDraft.Line::orderLineNumber)
              .containsExactly(1000, 2000);
        });
    assertThat(publisher.posted).containsExactly(id);
  }

  @Test
  void doesNotCallSageX3AgainOnceTheOutcomeIsKnown() {
    UUID id = UUID.randomUUID();
    service.post(id, matched("20"));

    service.post(id, matched("20"));

    assertThat(sageX3.created).hasSize(1);
    assertThat(publisher.posted).hasSize(1);
  }

  @Test
  void reusesTheDocumentFoundInSageX3AfterACrash() {
    sageX3.existing.put("F0001|FA-2026-0042", "FAF2612-000777");

    Posting posting = service.post(UUID.randomUUID(), matched("20"));

    assertThat(posting.x3DocumentNumber()).isEqualTo("FAF2612-000777");
    assertThat(sageX3.created).isEmpty();
  }

  @Test
  void recordsAndAnnouncesARefusalOfSageX3() {
    sageX3.refusal = "Période comptable fermée";
    UUID id = UUID.randomUUID();

    Posting posting = service.post(id, matched("20"));

    assertThat(posting.status()).isEqualTo(PostingStatus.REJECTED);
    assertThat(posting.rejectionReason()).isEqualTo("REFUSED_BY_SAGE_X3");
    assertThat(posting.x3Message()).isEqualTo("Période comptable fermée");
    assertThat(posting.buyerCode()).isEqualTo("ACH01");
    assertThat(publisher.rejected).containsExactly(id);
  }

  @Test
  void rejectsWithoutCallingSageX3WhenARateHasNoTaxCode() {
    Posting posting = service.post(UUID.randomUUID(), matched("7"));

    assertThat(posting.rejectionReason()).isEqualTo("UNMAPPED_VAT_RATE");
    assertThat(sageX3.calls).isZero();
  }

  @Test
  void anOutageLeavesNoTraceSoThatTheMessageIsRetried() {
    sageX3.down = true;

    assertThatThrownBy(() -> service.post(UUID.randomUUID(), matched("20")))
        .isInstanceOf(X3UnavailableException.class);
    assertThat(postings.all).isEmpty();
    assertThat(publisher.posted).isEmpty();
    assertThat(publisher.rejected).isEmpty();
  }

  @Test
  void anUnknownOrderIsReportedAsNotFound() {
    assertThatThrownBy(() -> service.find("CF00000000"))
        .isInstanceOf(PurchaseOrderNotFoundException.class);
  }

  private static final class FakeSageX3 implements SageX3Gateway {
    final Map<String, String> existing = new HashMap<>();
    final List<PurchaseInvoiceDraft> created = new ArrayList<>();
    String refusal;
    boolean down;
    int calls;

    @Override
    public Optional<PurchaseOrderView> findPurchaseOrder(String orderNumber) {
      calls++;
      return Optional.empty();
    }

    @Override
    public Optional<String> findPurchaseInvoice(String supplierCode, String supplierInvoiceNumber) {
      calls++;
      if (down) {
        throw new X3UnavailableException("down", null);
      }
      return Optional.ofNullable(existing.get(supplierCode + "|" + supplierInvoiceNumber));
    }

    @Override
    public String createPurchaseInvoice(PurchaseInvoiceDraft draft) {
      calls++;
      if (refusal != null) {
        throw new X3RejectedException(refusal);
      }
      created.add(draft);
      return "FAF2612-%06d".formatted(created.size());
    }
  }

  private static final class InMemoryPostings implements PostingRepository {
    final Map<UUID, Posting> all = new HashMap<>();

    @Override
    public Optional<Posting> find(UUID invoiceId) {
      return Optional.ofNullable(all.get(invoiceId));
    }

    @Override
    public void add(Posting posting) {
      all.put(posting.invoiceId(), posting);
    }
  }

  private static final class RecordingPublisher implements PostingEventPublisher {
    final List<UUID> posted = new ArrayList<>();
    final List<UUID> rejected = new ArrayList<>();

    @Override
    public void posted(Posting posting) {
      posted.add(posting.invoiceId());
    }

    @Override
    public void rejected(Posting posting) {
      rejected.add(posting.invoiceId());
    }
  }
}
