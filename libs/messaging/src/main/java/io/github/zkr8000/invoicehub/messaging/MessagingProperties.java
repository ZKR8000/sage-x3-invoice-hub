package io.github.zkr8000.invoicehub.messaging;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings of the messaging library, under {@code invoicehub.messaging}. Every value has a default
 * that suits a single-broker setup.
 */
@ConfigurationProperties("invoicehub.messaging")
public record MessagingProperties(@DefaultValue Outbox outbox, @DefaultValue TopicSettings topics) {

  /**
   * How the outbox is published.
   *
   * @param relayEnabled whether this instance publishes the outbox
   * @param relayInterval pause between two relay runs
   * @param batchSize messages published per run
   * @param sendTimeout how long the relay waits for Kafka to acknowledge one message
   */
  public record Outbox(
      @DefaultValue("true") boolean relayEnabled,
      @DefaultValue("PT1S") Duration relayInterval,
      @DefaultValue("100") int batchSize,
      @DefaultValue("PT10S") Duration sendTimeout) {}

  /**
   * How the topics are created.
   *
   * @param partitions partitions of every topic and dead-letter topic
   * @param replicas replication factor
   * @param deadLetterRetention how long a parked record is kept
   */
  public record TopicSettings(
      @DefaultValue("3") int partitions,
      @DefaultValue("1") short replicas,
      @DefaultValue("P14D") Duration deadLetterRetention) {}
}
