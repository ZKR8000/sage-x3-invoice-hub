package io.github.zkr8000.invoicehub.x3connector.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Connection to the Sage X3 folder, under {@code invoicehub.x3}.
 *
 * @param baseUrl root of the Sage X3 web server
 * @param folder Sage X3 folder (endpoint) the hub reads and writes
 * @param username service account of the hub in Sage X3
 * @param password its password, from the environment or a secret store, never from the repository
 * @param timeout connect and read timeout of one call
 * @param taxCodes VAT rate to the tax code of the folder
 * @param circuitBreaker when to stop calling Sage X3 for a while
 */
@ConfigurationProperties("invoicehub.x3")
@Validated
public record X3Properties(
    @NotNull URI baseUrl,
    @NotBlank String folder,
    @NotBlank String username,
    @NotBlank String password,
    @NotNull Duration timeout,
    @NotEmpty Map<BigDecimal, String> taxCodes,
    @Valid @NotNull CircuitBreaker circuitBreaker) {

  /**
   * When to stop calling Sage X3 for a while.
   *
   * @param failureRateThreshold percentage of failed calls that opens the circuit
   * @param slidingWindowSize number of recent calls the rate is computed on
   * @param waitInOpenState how long calls fail fast before Sage X3 is tried again
   */
  public record CircuitBreaker(
      @DecimalMin("1") @DecimalMax("100") float failureRateThreshold,
      @Min(2) int slidingWindowSize,
      @NotNull Duration waitInOpenState) {}

  @Override
  public String toString() {
    return "X3Properties[baseUrl=%s, folder=%s, username=%s, password=****, timeout=%s]"
        .formatted(baseUrl, folder, username, timeout);
  }
}
