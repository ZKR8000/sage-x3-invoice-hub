package io.github.zkr8000.invoicehub.x3connector.application;

/**
 * Sage X3 answered and refused the document for a business reason. Sending it again would get the
 * same answer, so it is not retried.
 */
public class X3RejectedException extends RuntimeException {

  private final String x3Message;

  public X3RejectedException(String x3Message) {
    super("Sage X3 refused the document: " + x3Message);
    this.x3Message = x3Message;
  }

  public String x3Message() {
    return x3Message;
  }
}
