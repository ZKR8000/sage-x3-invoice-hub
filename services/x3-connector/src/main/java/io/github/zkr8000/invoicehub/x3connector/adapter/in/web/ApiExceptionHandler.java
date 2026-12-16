package io.github.zkr8000.invoicehub.x3connector.adapter.in.web;

import io.github.zkr8000.invoicehub.x3connector.application.PostingNotFoundException;
import io.github.zkr8000.invoicehub.x3connector.application.PurchaseOrderNotFoundException;
import io.github.zkr8000.invoicehub.x3connector.application.X3UnavailableException;
import java.net.URI;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

  /** Seconds a caller should wait before asking again while Sage X3 is unavailable. */
  static final String RETRY_AFTER_SECONDS = "30";

  @ExceptionHandler(PurchaseOrderNotFoundException.class)
  ProblemDetail orderNotFound(PurchaseOrderNotFoundException e) {
    return problem(
        HttpStatus.NOT_FOUND,
        "purchase-order-not-found",
        "Purchase order not found",
        e.getMessage());
  }

  @ExceptionHandler(PostingNotFoundException.class)
  ProblemDetail postingNotFound(PostingNotFoundException e) {
    return problem(
        HttpStatus.NOT_FOUND, "posting-not-found", "Not handed to Sage X3", e.getMessage());
  }

  @ExceptionHandler(X3UnavailableException.class)
  ResponseEntity<ProblemDetail> unavailable(X3UnavailableException e) {
    logger.warn("Sage X3 unavailable: " + e.getMessage());
    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
        .header(HttpHeaders.RETRY_AFTER, RETRY_AFTER_SECONDS)
        .body(
            problem(
                HttpStatus.SERVICE_UNAVAILABLE,
                "sage-x3-unavailable",
                "Sage X3 unavailable",
                "Sage X3 cannot be reached at the moment"));
  }

  private static ProblemDetail problem(
      HttpStatus status, String type, String title, String detail) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setType(URI.create("/problems/" + type));
    problem.setTitle(title);
    return problem;
  }
}
