package io.github.zkr8000.invoicehub.messaging;

import java.util.UUID;
import org.slf4j.MDC;

/**
 * The correlation id of the current request or message, kept in the logging context so that every
 * log line and every published event carries it.
 */
public final class CorrelationId {

  public static final String MDC_KEY = "correlationId";
  public static final String HEADER = "X-Correlation-Id";

  private CorrelationId() {}

  /** The current correlation id, or a new one if none is set. */
  public static String currentOrNew() {
    String current = MDC.get(MDC_KEY);
    return current != null ? current : UUID.randomUUID().toString();
  }

  public static void set(String correlationId) {
    if (correlationId == null || correlationId.isBlank()) {
      MDC.remove(MDC_KEY);
    } else {
      MDC.put(MDC_KEY, correlationId);
    }
  }

  public static void clear() {
    MDC.remove(MDC_KEY);
  }
}
