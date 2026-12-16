package io.github.zkr8000.invoicehub.intake.domain;

import java.math.BigDecimal;

/**
 * One line as read from the document. Nothing is assumed valid here: {@link InvoiceValidator}
 * checks it.
 *
 * @param orderNumber purchase order the line refers to, may be null
 * @param orderLineNumber line of that order, may be null
 */
public record InvoiceLine(
    int lineNumber,
    String itemCode,
    String description,
    BigDecimal quantity,
    BigDecimal unitNetPrice,
    BigDecimal lineNetAmount,
    BigDecimal vatRate,
    String orderNumber,
    Integer orderLineNumber) {}
