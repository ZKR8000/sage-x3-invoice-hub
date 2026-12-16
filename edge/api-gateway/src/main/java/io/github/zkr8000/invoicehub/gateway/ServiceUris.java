package io.github.zkr8000.invoicehub.gateway;

import jakarta.validation.constraints.NotNull;
import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Where each service listens inside the private network. */
@ConfigurationProperties("invoicehub.gateway.services")
@Validated
public record ServiceUris(
    @NotNull URI intake,
    @NotNull URI matching,
    @NotNull URI x3Connector,
    @NotNull URI notification) {}
