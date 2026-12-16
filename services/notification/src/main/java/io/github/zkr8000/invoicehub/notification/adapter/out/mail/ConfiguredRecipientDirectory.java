package io.github.zkr8000.invoicehub.notification.adapter.out.mail;

import io.github.zkr8000.invoicehub.notification.application.port.out.RecipientDirectory;
import java.util.Map;
import java.util.Optional;

/**
 * Addresses from configuration. Enough for a pilot; a directory service (LDAP, the HR system or the
 * users of Sage X3) would replace it behind the same port.
 */
public class ConfiguredRecipientDirectory implements RecipientDirectory {

  private final Map<String, String> buyers;
  private final String accountsPayable;

  public ConfiguredRecipientDirectory(Map<String, String> buyers, String accountsPayable) {
    this.buyers = Map.copyOf(buyers);
    this.accountsPayable = accountsPayable;
  }

  @Override
  public Optional<String> buyer(String buyerCode) {
    return Optional.ofNullable(buyers.get(buyerCode));
  }

  @Override
  public String accountsPayable() {
    return accountsPayable;
  }
}
