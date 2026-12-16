package io.github.zkr8000.invoicehub.notification.application.port.out;

import java.util.Optional;

/** Who receives what. */
public interface RecipientDirectory {

  Optional<String> buyer(String buyerCode);

  String accountsPayable();
}
