package io.github.zkr8000.invoicehub.x3connector.adapter.out.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataPostingRepository extends JpaRepository<PostingJpaEntity, UUID> {}
