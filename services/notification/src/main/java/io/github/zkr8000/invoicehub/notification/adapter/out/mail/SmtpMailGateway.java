package io.github.zkr8000.invoicehub.notification.adapter.out.mail;

import io.github.zkr8000.invoicehub.notification.application.MailDeliveryException;
import io.github.zkr8000.invoicehub.notification.application.port.out.MailGateway;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

public class SmtpMailGateway implements MailGateway {

  private final JavaMailSender sender;
  private final String from;

  public SmtpMailGateway(JavaMailSender sender, String from) {
    this.sender = sender;
    this.from = from;
  }

  @Override
  public void send(String recipient, String subject, String body) {
    var message = new SimpleMailMessage();
    message.setFrom(from);
    message.setTo(recipient);
    message.setSubject(subject);
    message.setText(body);
    try {
      sender.send(message);
    } catch (MailException e) {
      throw new MailDeliveryException(e.getMessage(), e);
    }
  }
}
