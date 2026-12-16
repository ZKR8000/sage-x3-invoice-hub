package io.github.zkr8000.invoicehub.intake.domain;

import static io.github.zkr8000.invoicehub.intake.InvoiceFixtures.line;
import static io.github.zkr8000.invoicehub.intake.InvoiceFixtures.validContent;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;

class InvoiceValidatorTest {

  private static final LocalDate TODAY = LocalDate.of(2026, 12, 16);

  private final InvoiceValidator validator = new InvoiceValidator();

  @Test
  void aConsistentInvoiceHasNoError() {
    assertThat(validator.validate(validContent(), TODAY)).isEmpty();
  }

  @Test
  void rejectsAnInvalidSupplierSiren() {
    var invoice =
        with(c ->
            copy(
                c,
                "123456789",
                c.buyerSiren(),
                c.issueDate(),
                c.lines(),
                c.totalExclVat(),
                c.totalVat(),
                c.totalInclVat()));

    assertThat(codes(invoice)).containsExactly("INVALID_SUPPLIER_SIREN");
  }

  @Test
  void rejectsALineWhoseAmountIsNotQuantityTimesPrice() {
    var lines =
        List.of(
            line(1, "EMB-0001", "100", "1.25", "126.00", "20", 1000),
            line(2, "ETQ-0003", "2000", "0.035", "70.00", "20", 2000));
    var invoice =
        with(c ->
            copy(
                c,
                c.supplierSiren(),
                c.buyerSiren(),
                c.issueDate(),
                lines,
                new BigDecimal("196.00"),
                new BigDecimal("39.20"),
                new BigDecimal("235.20")));

    var errors = validator.validate(invoice, TODAY);

    assertThat(errors).extracting(ValidationError::code).containsExactly("LINE_AMOUNT_MISMATCH");
    assertThat(errors.getFirst().field()).isEqualTo("lines[0].lineNetAmount");
    assertThat(errors.getFirst().message()).contains("125.00").contains("126.00");
  }

  @Test
  void computesVatPerRateAndRoundsEachRateToTheCent() {
    // 10.05 at 5.5 % = 0.55275 -> 0.55 ; 10.05 at 20 % = 2.01 ; total VAT 2.56
    var lines =
        List.of(
            line(1, "A", "1", "10.05", "10.05", "5.5", null),
            line(2, "B", "1", "10.05", "10.05", "20", null));
    var invoice =
        with(c ->
            copy(
                c,
                c.supplierSiren(),
                c.buyerSiren(),
                c.issueDate(),
                lines,
                new BigDecimal("20.10"),
                new BigDecimal("2.56"),
                new BigDecimal("22.66")));

    assertThat(validator.validate(invoice, TODAY)).isEmpty();
  }

  @Test
  void rejectsWrongTotals() {
    var invoice =
        with(c ->
            copy(
                c,
                c.supplierSiren(),
                c.buyerSiren(),
                c.issueDate(),
                c.lines(),
                new BigDecimal("195.01"),
                new BigDecimal("38.99"),
                new BigDecimal("234.01")));

    assertThat(codes(invoice))
        .containsExactlyInAnyOrder(
            "TOTAL_EXCL_VAT_MISMATCH", "VAT_MISMATCH", "TOTAL_INCL_VAT_MISMATCH");
  }

  @Test
  void rejectsAnIssueDateInTheFuture() {
    var invoice =
        with(c ->
            copy(
                c,
                c.supplierSiren(),
                c.buyerSiren(),
                TODAY.plusDays(1),
                c.lines(),
                c.totalExclVat(),
                c.totalVat(),
                c.totalInclVat()));

    assertThat(codes(invoice)).contains("ISSUE_DATE_IN_FUTURE");
  }

  @Test
  void rejectsAVatRateThatIsNotFrench() {
    var lines = List.of(line(1, "A", "1", "100", "100.00", "19", null));
    var invoice =
        with(c ->
            copy(
                c,
                c.supplierSiren(),
                c.buyerSiren(),
                c.issueDate(),
                lines,
                new BigDecimal("100.00"),
                new BigDecimal("19.00"),
                new BigDecimal("119.00")));

    assertThat(codes(invoice)).containsExactly("UNKNOWN_VAT_RATE");
  }

  @Test
  void reportsEveryProblemAtOnce() {
    var invoice =
        with(c ->
            copy(
                c,
                "000",
                null,
                TODAY.plusDays(3),
                List.of(),
                c.totalExclVat(),
                c.totalVat(),
                c.totalInclVat()));

    assertThat(codes(invoice))
        .containsExactlyInAnyOrder(
            "INVALID_SUPPLIER_SIREN", "INVALID_BUYER_SIREN", "ISSUE_DATE_IN_FUTURE", "NO_LINES");
  }

  private List<String> codes(InvoiceContent invoice) {
    return validator.validate(invoice, TODAY).stream().map(ValidationError::code).toList();
  }

  private static InvoiceContent with(UnaryOperator<InvoiceContent> change) {
    return change.apply(validContent());
  }

  private static InvoiceContent copy(
      InvoiceContent c,
      String supplierSiren,
      String buyerSiren,
      LocalDate issueDate,
      List<InvoiceLine> lines,
      BigDecimal exclVat,
      BigDecimal vat,
      BigDecimal inclVat) {
    return new InvoiceContent(
        supplierSiren,
        c.supplierName(),
        buyerSiren,
        c.invoiceNumber(),
        issueDate,
        c.dueDate(),
        c.currency(),
        exclVat,
        vat,
        inclVat,
        lines);
  }
}
