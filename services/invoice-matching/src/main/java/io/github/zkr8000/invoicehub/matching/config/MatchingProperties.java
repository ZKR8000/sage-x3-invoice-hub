package io.github.zkr8000.invoicehub.matching.config;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Settings of the matching, under {@code invoicehub.matching}.
 *
 * @param priceTolerancePercent largest accepted price increase over the order price, in percent
 * @param x3ConnectorUrl base URL of x3-connector
 * @param x3ConnectorTimeout connect and read timeout of calls to x3-connector
 */
@ConfigurationProperties("invoicehub.matching")
@Validated
public record MatchingProperties(
    @NotNull @DecimalMin("0") BigDecimal priceTolerancePercent,
    @NotNull URI x3ConnectorUrl,
    @NotNull Duration x3ConnectorTimeout) {}
