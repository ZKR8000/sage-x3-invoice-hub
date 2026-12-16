package io.github.zkr8000.invoicehub.x3connector.adapter.out.persistence;

import io.github.zkr8000.invoicehub.x3connector.application.port.out.PostingRepository;
import io.github.zkr8000.invoicehub.x3connector.domain.Posting;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaPostingRepository implements PostingRepository {

  private final SpringDataPostingRepository jpa;

  JpaPostingRepository(SpringDataPostingRepository jpa) {
    this.jpa = jpa;
  }

  @Override
  public Optional<Posting> find(UUID invoiceId) {
    return jpa.findById(invoiceId).map(JpaPostingRepository::toDomain);
  }

  @Override
  public void add(Posting posting) {
    var entity = new PostingJpaEntity();
    entity.invoiceId = posting.invoiceId();
    entity.supplierSiren = posting.supplierSiren();
    entity.supplierInvoiceNumber = posting.supplierInvoiceNumber();
    entity.supplierCode = posting.supplierCode();
    entity.buyerCode = posting.buyerCode();
    entity.status = posting.status();
    entity.x3DocumentNumber = posting.x3DocumentNumber();
    entity.rejectionReason = posting.rejectionReason();
    entity.x3Message = posting.x3Message();
    entity.recordedAt = posting.recordedAt();
    jpa.save(entity);
  }

  private static Posting toDomain(PostingJpaEntity e) {
    return Posting.restore(
        e.invoiceId,
        e.supplierSiren,
        e.supplierInvoiceNumber,
        e.supplierCode,
        e.buyerCode,
        e.status,
        e.x3DocumentNumber,
        e.rejectionReason,
        e.x3Message,
        e.recordedAt);
  }
}
