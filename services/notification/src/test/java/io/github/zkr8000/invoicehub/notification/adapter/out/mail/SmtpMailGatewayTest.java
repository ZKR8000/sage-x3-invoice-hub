package io.github.zkr8000.invoicehub.notification.adapter.out.mail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.GreenMailUtil;
import com.icegreen.greenmail.util.ServerSetupTest;
import io.github.zkr8000.invoicehub.notification.application.MailDeliveryException;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.mail.javamail.JavaMailSenderImpl;

/** Against a real SMTP server (GreenMail), not a mock of JavaMailSender. */
class SmtpMailGatewayTest {

  @RegisterExtension
  static final GreenMailExtension smtp = new GreenMailExtension(ServerSetupTest.SMTP.dynamicPort());

  @Test
  void sendsAPlainTextMessageWithAccents() throws Exception {
    var sender = new JavaMailSenderImpl();
    sender.setHost("localhost");
    sender.setPort(smtp.getSmtp().getPort());
    sender.setDefaultEncoding("UTF-8");

    new SmtpMailGateway(sender, "invoice-hub@demo.invalid")
        .send("acheteur@demo.invalid", "Facture en litige, décision attendue", "Écart de prix");

    MimeMessage[] received = smtp.getReceivedMessages();
    assertThat(received).hasSize(1);
    assertThat(received[0].getSubject()).isEqualTo("Facture en litige, décision attendue");
    assertThat(GreenMailUtil.getBody(received[0])).contains("=C3=89cart");
  }

  @Test
  void anUnreachableServerIsADeliveryFailure() {
    var sender = new JavaMailSenderImpl();
    sender.setHost("localhost");
    sender.setPort(1);

    assertThatThrownBy(() ->
            new SmtpMailGateway(sender, "invoice-hub@demo.invalid")
                .send("a@demo.invalid", "s", "b"))
        .isInstanceOf(MailDeliveryException.class);
  }
}
