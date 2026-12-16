package io.github.zkr8000.invoicehub.notification.adapter.out.persistence;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface SpringDataNotificationRepository extends JpaRepository<NotificationJpaEntity, UUID> {

  @Query(
      value =
          """
          select * from notification
          where status = 'PENDING' and next_attempt_at <= :now
          order by next_attempt_at
          limit :limit
          for update skip locked
          """,
      nativeQuery = true)
  List<NotificationJpaEntity> lockDue(@Param("now") Instant now, @Param("limit") int limit);

  List<NotificationJpaEntity> findByInvoiceIdOrderByCreatedAt(UUID invoiceId);
}
