package io.github.zkr8000.invoicehub.simulator;

import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Component;

/** Faults to inject into the folder API, to watch retries and the circuit breaker at work. */
@Component
class Chaos {

  record Settings(double failureRate, long latencyMs) {
    Settings {
      if (failureRate < 0 || failureRate > 1) {
        throw new IllegalArgumentException("failureRate is between 0 and 1");
      }
      if (latencyMs < 0 || latencyMs > 60_000) {
        throw new IllegalArgumentException("latencyMs is between 0 and 60000");
      }
    }
  }

  private volatile Settings settings = new Settings(0, 0);

  Settings settings() {
    return settings;
  }

  void apply(Settings settings) {
    this.settings = settings;
  }

  boolean shouldFail() {
    return settings.failureRate() > 0
        && ThreadLocalRandom.current().nextDouble() < settings.failureRate();
  }
}
