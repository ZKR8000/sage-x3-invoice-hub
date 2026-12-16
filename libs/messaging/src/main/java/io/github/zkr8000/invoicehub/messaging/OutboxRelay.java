package io.github.zkr8000.invoicehub.messaging;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

/**
 * Publishes pending outbox messages in creation order. A message that fails stops the batch, so
 * that the events of an invoice are never published out of order; it is retried at the next run.
 */
public class OutboxRelay {

  static final String EVENT_TYPE_HEADER = "eventType";

  private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

  private final OutboxRepository repository;
  private final KafkaTemplate<String, String> kafka;
  private final Clock clock;
  private final int batchSize;
  private final Duration sendTimeout;

  OutboxRelay(
      OutboxRepository repository,
      KafkaTemplate<String, String> kafka,
      Clock clock,
      int batchSize,
      Duration sendTimeout) {
    this.repository = repository;
    this.kafka = kafka;
    this.clock = clock;
    this.batchSize = batchSize;
    this.sendTimeout = sendTimeout;
  }

  @Scheduled(fixedDelayString = "${invoicehub.messaging.outbox.relay-interval:PT1S}")
  @Transactional
  public void relay() {
    int published = 0;
    for (OutboxMessage message : repository.lockPending(batchSize)) {
      try {
        send(message);
        message.markPublished(clock.instant());
        published++;
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        message.markFailed("interrupted");
        break;
      } catch (ExecutionException | TimeoutException | RuntimeException e) {
        message.markFailed(e.toString());
        log.warn(
            "Outbox message {} ({}) not published, will retry: {}",
            message.getId(),
            message.getEventType(),
            e.toString());
        break;
      }
    }
    if (published > 0) {
      log.debug("Published {} outbox message(s)", published);
    }
  }

  private void send(OutboxMessage message)
      throws InterruptedException, ExecutionException, TimeoutException {
    var record =
        new ProducerRecord<>(message.getTopic(), message.getMessageKey(), message.getPayload());
    record
        .headers()
        .add(EVENT_TYPE_HEADER, message.getEventType().getBytes(StandardCharsets.UTF_8));
    kafka.send(record).get(sendTimeout.toMillis(), TimeUnit.MILLISECONDS);
  }
}
