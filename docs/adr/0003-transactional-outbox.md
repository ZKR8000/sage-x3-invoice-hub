# 3. Transactional outbox for every published event

Status: accepted

## Context

Saving an invoice and publishing `invoice.received.v1` are two systems. Writing to the database then to Kafka loses the event if the process stops in between; publishing first may announce a change that is then rolled back.

## Decision

The event is written to an `outbox` table in the same transaction as the change. A relay reads the outbox in order and publishes, then marks the row sent. Consumers are idempotent because the relay may publish a row twice after a crash.

## Consequences

At-least-once delivery, no lost and no phantom events. A small delay between the commit and the publication (the relay polls every second). Debezium could replace the polling relay later without changing the services.
