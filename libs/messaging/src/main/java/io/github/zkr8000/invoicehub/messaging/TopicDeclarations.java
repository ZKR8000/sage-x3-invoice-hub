package io.github.zkr8000.invoicehub.messaging;

import io.github.zkr8000.invoicehub.contracts.Topics;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.kafka.config.TopicBuilder;

/** The topics of the hub as Kafka should create them. */
final class TopicDeclarations {

  private TopicDeclarations() {}

  /**
   * Every topic and its dead-letter topic. A dead-letter topic has as many partitions as its topic,
   * because a parked record keeps its partition, and is kept longer, to leave time to replay it.
   */
  static List<NewTopic> all(int partitions, short replicas, Duration deadLetterRetention) {
    var topics = new ArrayList<NewTopic>();
    for (String topic : Topics.ALL) {
      topics.add(TopicBuilder.name(topic).partitions(partitions).replicas(replicas).build());
      topics.add(
          TopicBuilder.name(Topics.deadLetter(topic))
              .partitions(partitions)
              .replicas(replicas)
              .config(
                  TopicConfig.RETENTION_MS_CONFIG, String.valueOf(deadLetterRetention.toMillis()))
              .build());
    }
    return List.copyOf(topics);
  }
}
