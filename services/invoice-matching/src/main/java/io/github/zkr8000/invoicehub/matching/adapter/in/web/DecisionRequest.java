package io.github.zkr8000.invoicehub.matching.adapter.in.web;

import io.github.zkr8000.invoicehub.matching.domain.BuyerDecision;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DecisionRequest(@NotNull BuyerDecision decision, @Size(max = 2000) String comment) {}
