package io.github.zkr8000.invoicehub.messaging;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface OutboxRepository extends JpaRepository<OutboxMessage, UUID> {

  /**
   * Oldest unpublished messages, locked for this transaction. {@code SKIP LOCKED} lets several
   * instances of a service relay in parallel without publishing the same row twice.
   */
  @Query(
      value =
          """
          select * from outbox_message
          where published_at is null
          order by created_at
          limit :batchSize
          for update skip locked
          """,
      nativeQuery = true)
  List<OutboxMessage> lockPending(@Param("batchSize") int batchSize);

  long countByPublishedAtIsNull();
}
