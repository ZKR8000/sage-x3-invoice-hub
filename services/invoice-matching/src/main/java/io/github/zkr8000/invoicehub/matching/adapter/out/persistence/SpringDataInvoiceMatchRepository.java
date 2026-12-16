package io.github.zkr8000.invoicehub.matching.adapter.out.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataInvoiceMatchRepository extends JpaRepository<InvoiceMatchJpaEntity, UUID> {}
