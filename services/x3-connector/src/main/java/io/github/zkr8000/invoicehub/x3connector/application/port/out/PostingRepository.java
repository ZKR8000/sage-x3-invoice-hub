package io.github.zkr8000.invoicehub.x3connector.application.port.out;

import io.github.zkr8000.invoicehub.x3connector.domain.Posting;
import java.util.Optional;
import java.util.UUID;

public interface PostingRepository {

  Optional<Posting> find(UUID invoiceId);

  void add(Posting posting);
}
