package io.github.zkr8000.invoicehub.simulator;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controls of the simulator itself, for demos. Unauthenticated: the simulator is only ever reached
 * from the private network of the compose stack.
 */
@RestController
@RequestMapping("/simulator")
class SimulatorController {

  private final Chaos chaos;
  private final Folder folder;

  SimulatorController(Chaos chaos, Folder folder) {
    this.chaos = chaos;
    this.folder = folder;
  }

  @GetMapping("/chaos")
  Chaos.Settings chaos() {
    return chaos.settings();
  }

  /** Example: {@code {"failureRate": 1.0, "latencyMs": 0}} takes Sage X3 down. */
  @PutMapping("/chaos")
  Chaos.Settings chaos(@RequestBody Chaos.Settings settings) {
    chaos.apply(settings);
    return settings;
  }

  @PostMapping("/reset")
  ResponseEntity<Void> reset() {
    folder.reset();
    chaos.apply(new Chaos.Settings(0, 0));
    return ResponseEntity.noContent().build();
  }

  @ExceptionHandler(IllegalArgumentException.class)
  ResponseEntity<String> invalid(IllegalArgumentException e) {
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
  }
}
