package io.github.zkr8000.invoicehub.intake.domain;

import io.github.zkr8000.invoicehub.kernel.Siren;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Checks that an invoice is complete and arithmetically consistent. It reports every problem at
 * once, so that the supplier can fix the document in one go.
 *
 * <p>Amounts are compared to the cent: line amount = quantity × unit price; total excl. VAT = sum
 * of the lines; VAT = sum over each rate of (base × rate), each rounded half-up; total incl. VAT =
 * excl. VAT + VAT.
 */
public class InvoiceValidator {

  /** VAT rates applicable in metropolitan France, plus zero for exempt lines. */
  public static final Set<BigDecimal> FRENCH_VAT_RATES =
      Set.of(
          new BigDecimal("20"),
          new BigDecimal("10"),
          new BigDecimal("5.5"),
          new BigDecimal("2.1"),
          BigDecimal.ZERO);

  private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

  public List<ValidationError> validate(InvoiceContent invoice, LocalDate today) {
    var errors = new ArrayList<ValidationError>();
    checkParties(invoice, errors);
    checkHeader(invoice, today, errors);
    if (invoice.lines().isEmpty()) {
      errors.add(new ValidationError("NO_LINES", "lines", "The invoice has no line"));
      return errors;
    }
    checkLines(invoice.lines(), errors);
    if (invoice.lines().stream().allMatch(InvoiceValidator::hasAmounts)) {
      checkTotals(invoice, errors);
    }
    return errors;
  }

  private static void checkParties(InvoiceContent invoice, List<ValidationError> errors) {
    if (!Siren.isValid(invoice.supplierSiren())) {
      errors.add(
          new ValidationError(
              "INVALID_SUPPLIER_SIREN",
              "supplierSiren",
              "Supplier SIREN is missing or invalid: " + invoice.supplierSiren()));
    }
    if (!Siren.isValid(invoice.buyerSiren())) {
      errors.add(
          new ValidationError(
              "INVALID_BUYER_SIREN",
              "buyerSiren",
              "Buyer SIREN is missing or invalid: " + invoice.buyerSiren()));
    }
  }

  private static void checkHeader(
      InvoiceContent invoice, LocalDate today, List<ValidationError> errors) {
    if (invoice.invoiceNumber() == null || invoice.invoiceNumber().isBlank()) {
      errors.add(new ValidationError("MISSING_NUMBER", "invoiceNumber", "Invoice number missing"));
    }
    if (invoice.issueDate() == null) {
      errors.add(new ValidationError("MISSING_ISSUE_DATE", "issueDate", "Issue date missing"));
    } else if (invoice.issueDate().isAfter(today)) {
      errors.add(
          new ValidationError(
              "ISSUE_DATE_IN_FUTURE",
              "issueDate",
              "Issue date is in the future: " + invoice.issueDate()));
    }
    if (invoice.issueDate() != null
        && invoice.dueDate() != null
        && invoice.dueDate().isBefore(invoice.issueDate())) {
      errors.add(
          new ValidationError("DUE_BEFORE_ISSUE", "dueDate", "Due date is before the issue date"));
    }
    if (!isCurrency(invoice.currency())) {
      errors.add(
          new ValidationError(
              "INVALID_CURRENCY", "currency", "Unknown currency code: " + invoice.currency()));
    }
    if (invoice.totalExclVat() == null
        || invoice.totalVat() == null
        || invoice.totalInclVat() == null) {
      errors.add(new ValidationError("MISSING_TOTALS", "totals", "Invoice totals missing"));
    }
  }

  private static void checkLines(List<InvoiceLine> lines, List<ValidationError> errors) {
    for (int i = 0; i < lines.size(); i++) {
      InvoiceLine line = lines.get(i);
      String at = "lines[" + i + "]";
      if (!hasAmounts(line)) {
        errors.add(
            new ValidationError(
                "INCOMPLETE_LINE",
                at,
                "Line " + line.lineNumber() + " lacks quantity, price, amount or VAT rate"));
        continue;
      }
      if (line.quantity().signum() <= 0) {
        errors.add(
            new ValidationError(
                "NON_POSITIVE_QUANTITY",
                at + ".quantity",
                "Line " + line.lineNumber() + ": quantity must be positive"));
      }
      if (line.unitNetPrice().signum() < 0) {
        errors.add(
            new ValidationError(
                "NEGATIVE_PRICE",
                at + ".unitNetPrice",
                "Line " + line.lineNumber() + ": negative price"));
      }
      BigDecimal expected = cents(line.quantity().multiply(line.unitNetPrice()));
      if (expected.compareTo(line.lineNetAmount()) != 0) {
        errors.add(
            new ValidationError(
                "LINE_AMOUNT_MISMATCH",
                at + ".lineNetAmount",
                "Line %d: %s × %s = %s, invoice says %s"
                    .formatted(
                        line.lineNumber(),
                        line.quantity().toPlainString(),
                        line.unitNetPrice().toPlainString(),
                        expected.toPlainString(),
                        line.lineNetAmount().toPlainString())));
      }
      if (FRENCH_VAT_RATES.stream().noneMatch(rate -> rate.compareTo(line.vatRate()) == 0)) {
        errors.add(
            new ValidationError(
                "UNKNOWN_VAT_RATE",
                at + ".vatRate",
                "Line "
                    + line.lineNumber()
                    + ": VAT rate "
                    + line.vatRate()
                    + " % is not a French rate"));
      }
    }
  }

  private static void checkTotals(InvoiceContent invoice, List<ValidationError> errors) {
    if (invoice.totalExclVat() == null
        || invoice.totalVat() == null
        || invoice.totalInclVat() == null) {
      return;
    }
    BigDecimal sumOfLines =
        invoice.lines().stream()
            .map(InvoiceLine::lineNetAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    if (sumOfLines.compareTo(invoice.totalExclVat()) != 0) {
      errors.add(
          new ValidationError(
              "TOTAL_EXCL_VAT_MISMATCH",
              "totalExclVat",
              "Sum of lines is %s, total excl. VAT is %s"
                  .formatted(sumOfLines.toPlainString(), invoice.totalExclVat().toPlainString())));
    }

    Map<BigDecimal, BigDecimal> baseByRate = new TreeMap<>();
    for (InvoiceLine line : invoice.lines()) {
      baseByRate.merge(line.vatRate().stripTrailingZeros(), line.lineNetAmount(), BigDecimal::add);
    }
    BigDecimal expectedVat =
        baseByRate.entrySet().stream()
            .map(e -> cents(e.getValue().multiply(e.getKey()).divide(HUNDRED)))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    if (expectedVat.compareTo(invoice.totalVat()) != 0) {
      errors.add(
          new ValidationError(
              "VAT_MISMATCH",
              "totalVat",
              "VAT computed by rate is %s, invoice says %s"
                  .formatted(expectedVat.toPlainString(), invoice.totalVat().toPlainString())));
    }
    if (invoice.totalExclVat().add(invoice.totalVat()).compareTo(invoice.totalInclVat()) != 0) {
      errors.add(
          new ValidationError(
              "TOTAL_INCL_VAT_MISMATCH",
              "totalInclVat",
              "Total excl. VAT + VAT is not the total incl. VAT"));
    }
  }

  private static boolean hasAmounts(InvoiceLine line) {
    return line.quantity() != null
        && line.unitNetPrice() != null
        && line.lineNetAmount() != null
        && line.vatRate() != null;
  }

  private static boolean isCurrency(String code) {
    if (code == null) {
      return false;
    }
    try {
      Currency.getInstance(code);
      return true;
    } catch (IllegalArgumentException e) {
      return false;
    }
  }

  private static BigDecimal cents(BigDecimal value) {
    return value.setScale(2, RoundingMode.HALF_UP);
  }
}
