package io.github.zkr8000.invoicehub.notification.config;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Settings of the notifications, under {@code invoicehub.notification}.
 *
 * @param from sender address
 * @param accountsPayable shared mailbox of accounts payable
 * @param buyers buyer code (as in Sage X3) to e-mail address
 * @param batchSize notifications sent per dispatch
 * @param maxAttempts attempts before a notification is abandoned
 * @param firstRetryDelay delay after the first failure, doubled after each failure
 * @param maxRetryDelay longest delay between two attempts
 */
@ConfigurationProperties("invoicehub.notification")
@Validated
public record NotificationProperties(
    @NotBlank @Email String from,
    @NotBlank @Email String accountsPayable,
    @NotNull Map<String, @Email String> buyers,
    @Min(1) int batchSize,
    @Min(1) int maxAttempts,
    @NotNull Duration firstRetryDelay,
    @NotNull Duration maxRetryDelay) {}
