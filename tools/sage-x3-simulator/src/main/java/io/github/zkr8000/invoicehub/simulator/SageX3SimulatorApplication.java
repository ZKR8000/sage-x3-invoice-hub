package io.github.zkr8000.invoicehub.simulator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Imitates the REST API of one Sage X3 folder closely enough to run the hub end to end: purchase
 * orders, suppliers and purchase invoices, with the checks Sage X3 would make and a switch to
 * inject outages. It is not Sage X3 and holds fictitious data only.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class SageX3SimulatorApplication {

  public static void main(String[] args) {
    SpringApplication.run(SageX3SimulatorApplication.class, args);
  }
}
