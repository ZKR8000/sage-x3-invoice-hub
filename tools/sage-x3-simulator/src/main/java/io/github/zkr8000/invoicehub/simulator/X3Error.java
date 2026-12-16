package io.github.zkr8000.invoicehub.simulator;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;

/** An error answered the way the Sage X3 REST API does: a list of diagnoses. */
class X3Error extends RuntimeException {

  private final HttpStatus status;
  private final List<String> messages;

  X3Error(HttpStatus status, List<String> messages) {
    super(String.join(" | ", messages));
    this.status = status;
    this.messages = List.copyOf(messages);
  }

  X3Error(HttpStatus status, String message) {
    this(status, List.of(message));
  }

  HttpStatus status() {
    return status;
  }

  Map<String, Object> body() {
    return body(messages);
  }

  static Map<String, Object> body(List<String> messages) {
    return Map.of(
        "$diagnoses",
        messages.stream().map(m -> Map.of("$severity", "error", "$message", m)).toList());
  }
}
