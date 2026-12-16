package io.github.zkr8000.invoicehub.matching.domain;

/** An operation that the current status of the match does not allow. */
public class IllegalTransitionException extends RuntimeException {

  public IllegalTransitionException(String message) {
    super(message);
  }
}
