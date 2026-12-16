package io.github.zkr8000.invoicehub.intake.adapter.in.web;

import io.github.zkr8000.invoicehub.intake.application.DuplicateInvoiceException;
import io.github.zkr8000.invoicehub.intake.application.InvoiceNotFoundException;
import io.github.zkr8000.invoicehub.intake.application.UnreadableInvoiceException;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Maps application exceptions to RFC 9457 problem details. Framework errors (malformed request,
 * upload too large…) are already answered as problem details by the base class.
 */
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

  @ExceptionHandler(UnreadableInvoiceException.class)
  ProblemDetail unreadable(UnreadableInvoiceException e) {
    return problem(HttpStatus.BAD_REQUEST, Problems.UNREADABLE_INVOICE, "Unreadable invoice", e);
  }

  @ExceptionHandler(DuplicateInvoiceException.class)
  ProblemDetail duplicate(DuplicateInvoiceException e) {
    ProblemDetail problem =
        problem(HttpStatus.CONFLICT, Problems.DUPLICATE_INVOICE, "Duplicate invoice", e);
    problem.setProperty("supplierSiren", e.supplierSiren());
    problem.setProperty("invoiceNumber", e.invoiceNumber());
    return problem;
  }

  @ExceptionHandler(InvoiceNotFoundException.class)
  ProblemDetail notFound(InvoiceNotFoundException e) {
    return problem(HttpStatus.NOT_FOUND, Problems.INVOICE_NOT_FOUND, "Invoice not found", e);
  }

  private static ProblemDetail problem(
      HttpStatus status, URI type, String title, RuntimeException e) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, e.getMessage());
    problem.setType(type);
    problem.setTitle(title);
    return problem;
  }
}
