package io.github.zkr8000.invoicehub.simulator;

import java.time.LocalDate;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings of the simulator, under {@code simulator}.
 *
 * @param folder the only folder the simulator answers for
 * @param username user the hub must present (HTTP Basic)
 * @param password its password
 * @param firstOpenDate first date of the open accounting period; earlier invoices are refused
 */
@ConfigurationProperties("simulator")
public record SimulatorProperties(
    String folder, String username, String password, LocalDate firstOpenDate) {}
