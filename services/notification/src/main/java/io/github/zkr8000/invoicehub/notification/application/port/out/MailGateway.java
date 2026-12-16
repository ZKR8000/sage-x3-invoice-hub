package io.github.zkr8000.invoicehub.notification.application.port.out;

public interface MailGateway {

  /**
   * @throws io.github.zkr8000.invoicehub.notification.application.MailDeliveryException when the
   *     mail server does not accept the message
   */
  void send(String recipient, String subject, String body);
}
