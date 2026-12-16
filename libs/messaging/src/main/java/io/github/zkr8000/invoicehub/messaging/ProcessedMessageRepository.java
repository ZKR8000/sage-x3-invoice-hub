package io.github.zkr8000.invoicehub.messaging;

import org.springframework.data.jpa.repository.JpaRepository;

interface ProcessedMessageRepository
    extends JpaRepository<ProcessedMessage, ProcessedMessage.Key> {}
