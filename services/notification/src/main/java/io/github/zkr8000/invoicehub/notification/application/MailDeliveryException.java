package io.github.zkr8000.invoicehub.notification.application;

/** The mail server did not take the message. It will be tried again. */
public class MailDeliveryException extends RuntimeException {

  public MailDeliveryException(String message, Throwable cause) {
    super(message, cause);
  }
}
