package io.github.zkr8000.invoicehub.testsupport;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;

/**
 * Reads a topic from the beginning, the way a test checks what a service published. Waits for the
 * expected number of records, then keeps reading a little longer so that an unexpected extra record
 * (a duplicate) fails the test too.
 */
public final class KafkaTopicReader {

  private static final Duration TIMEOUT = Duration.ofSeconds(30);
  private static final Duration SETTLE = Duration.ofSeconds(3);
  private static final Duration POLL = Duration.ofMillis(500);

  private KafkaTopicReader() {}

  /** Values of exactly {@code expected} records, in the order they were read. */
  public static List<String> read(String bootstrapServers, String topic, int expected) {
    Map<String, Object> config =
        Map.of(
            ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
            bootstrapServers,
            ConsumerConfig.GROUP_ID_CONFIG,
            "test-" + topic + "-" + UUID.randomUUID(),
            ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
            "earliest");
    var values = new ArrayList<String>();
    try (var consumer =
        new KafkaConsumer<>(config, new StringDeserializer(), new StringDeserializer())) {
      consumer.subscribe(List.of(topic));
      long deadline = System.nanoTime() + TIMEOUT.toNanos();
      long settleUntil = Long.MAX_VALUE;
      while (System.nanoTime() < Math.min(deadline, settleUntil)) {
        consumer.poll(POLL).forEach(consumerRecord -> values.add(consumerRecord.value()));
        if (values.size() >= expected && settleUntil == Long.MAX_VALUE) {
          settleUntil = System.nanoTime() + SETTLE.toNanos();
        }
      }
    }
    assertThat(values).as("records on %s", topic).hasSize(expected);
    return values;
  }
}
