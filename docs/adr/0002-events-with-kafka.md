# 2. Events between services with Kafka, REST only for queries

Status: accepted

## Context

Matching must not stop when Sage X3 or a downstream service is slow. Some steps need data right away (the purchase order of an invoice).

## Decision

- State changes travel as events on Kafka (`invoice.received.v1`, `invoice.matched.v1`, `invoice.disputed.v1`, `invoice.posted.v1`, `invoice.posting-failed.v1`), keyed by invoice id so that the events of one invoice stay in order.
- Reads that need an immediate answer use synchronous REST (matching asks x3-connector for the purchase order).
- Event names carry a version; a breaking change creates a new topic version.

## Consequences

Services are decoupled in time. The price is eventual consistency: the status of an invoice is "received" for a moment before it becomes "matched". The API says so.
