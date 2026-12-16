package io.github.zkr8000.invoicehub.matching.adapter.in.web;

import io.github.zkr8000.invoicehub.matching.application.MatchNotFoundException;
import io.github.zkr8000.invoicehub.matching.application.NotYourInvoiceException;
import io.github.zkr8000.invoicehub.matching.domain.IllegalTransitionException;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

  @ExceptionHandler(MatchNotFoundException.class)
  ProblemDetail notFound(MatchNotFoundException e) {
    return problem(HttpStatus.NOT_FOUND, "match-not-found", "Match not found", e.getMessage());
  }

  @ExceptionHandler(NotYourInvoiceException.class)
  ProblemDetail notYours(NotYourInvoiceException e) {
    return problem(HttpStatus.FORBIDDEN, "not-your-invoice", "Not your invoice", e.getMessage());
  }

  @ExceptionHandler(IllegalTransitionException.class)
  ProblemDetail illegalTransition(IllegalTransitionException e) {
    return problem(HttpStatus.CONFLICT, "illegal-transition", "Not allowed now", e.getMessage());
  }

  @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
  ProblemDetail concurrentChange(ObjectOptimisticLockingFailureException e) {
    return problem(
        HttpStatus.CONFLICT,
        "concurrent-change",
        "Changed by someone else",
        "The match was changed at the same time; read it again");
  }

  private static ProblemDetail problem(
      HttpStatus status, String type, String title, String detail) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setType(URI.create("/problems/" + type));
    problem.setTitle(title);
    return problem;
  }
}
