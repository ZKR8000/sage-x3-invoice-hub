package io.github.zkr8000.invoicehub.x3connector.application;

/** Sage X3 did not answer, answered with a server error, or its circuit breaker is open. */
public class X3UnavailableException extends RuntimeException {

  public X3UnavailableException(String message, Throwable cause) {
    super(message, cause);
  }
}
