package io.github.zkr8000.invoicehub.notification.config;

import io.github.zkr8000.invoicehub.notification.adapter.out.mail.ConfiguredRecipientDirectory;
import io.github.zkr8000.invoicehub.notification.adapter.out.mail.SmtpMailGateway;
import io.github.zkr8000.invoicehub.notification.application.MessageComposer;
import io.github.zkr8000.invoicehub.notification.application.NotificationService;
import io.github.zkr8000.invoicehub.notification.application.port.out.MailGateway;
import io.github.zkr8000.invoicehub.notification.application.port.out.NotificationRepository;
import io.github.zkr8000.invoicehub.notification.application.port.out.RecipientDirectory;
import io.github.zkr8000.invoicehub.notification.domain.DeliveryPolicy;
import java.time.Clock;
import java.util.UUID;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(NotificationProperties.class)
class NotificationConfiguration {

  @Bean
  MailGateway mailGateway(JavaMailSender sender, NotificationProperties properties) {
    return new SmtpMailGateway(sender, properties.from());
  }

  @Bean
  RecipientDirectory recipientDirectory(NotificationProperties properties) {
    return new ConfiguredRecipientDirectory(properties.buyers(), properties.accountsPayable());
  }

  @Bean
  NotificationService notificationService(
      NotificationRepository notifications,
      RecipientDirectory recipients,
      MailGateway mail,
      NotificationProperties properties,
      Clock clock) {
    return new NotificationService(
        notifications,
        recipients,
        mail,
        new MessageComposer(),
        new DeliveryPolicy(
            properties.maxAttempts(), properties.firstRetryDelay(), properties.maxRetryDelay()),
        UUID::randomUUID,
        clock,
        properties.batchSize());
  }
}
