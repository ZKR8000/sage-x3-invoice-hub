package io.github.zkr8000.invoicehub.intake.adapter.out.persistence;

import io.github.zkr8000.invoicehub.intake.domain.InvoiceStatus;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataInvoiceRepository extends JpaRepository<InvoiceJpaEntity, UUID> {

  boolean existsBySupplierSirenAndInvoiceNumberAndStatus(
      String supplierSiren, String invoiceNumber, InvoiceStatus status);
}
