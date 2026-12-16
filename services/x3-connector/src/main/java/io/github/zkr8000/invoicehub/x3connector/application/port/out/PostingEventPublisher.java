package io.github.zkr8000.invoicehub.x3connector.application.port.out;

import io.github.zkr8000.invoicehub.x3connector.domain.Posting;

public interface PostingEventPublisher {

  void posted(Posting posting);

  void rejected(Posting posting);
}
