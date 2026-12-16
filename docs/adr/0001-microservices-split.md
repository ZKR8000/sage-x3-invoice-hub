# 1. Split by business capability, four services

Status: accepted

## Context

The hub receives invoices, matches them, talks to Sage X3 and notifies people. These capabilities change at different speeds and for different reasons: matching rules change with purchasing policy, the Sage X3 connector changes with the ERP version, intake changes with invoice formats.

## Decision

Four services: invoice-intake, invoice-matching, x3-connector, notification, behind an API gateway. Each owns its data.

## Consequences

- A Sage X3 upgrade touches one service.
- More moving parts than a monolith: one database per service, events, distributed tracing. For a team of one, a modular monolith would be simpler; the split is chosen here to show how the boundaries, the events and the failure handling are done, and the boundaries are the same ones a modular monolith would have.
