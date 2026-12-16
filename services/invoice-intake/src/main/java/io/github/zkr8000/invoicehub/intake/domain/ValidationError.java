package io.github.zkr8000.invoicehub.intake.domain;

/**
 * A reason to reject an invoice.
 *
 * @param code stable identifier, for clients and statistics
 * @param field the part of the invoice concerned, such as {@code lines[2].lineNetAmount}
 * @param message explanation for a person
 */
public record ValidationError(String code, String field, String message) {}
