# 9. Resilience toward Sage X3

Status: accepted

## Context

Sage X3 is the slowest and least available system the hub depends on: batch windows, upgrades, a web server restarted at night. An outage must delay invoices, never lose them, and must not pile up blocked threads or open database transactions.

## Decision

- **Timeouts** on every call (5 s, connect and read).
- **Circuit breaker** (Resilience4j) around all calls: when half of the last ten calls failed for lack of an answer, calls fail at once for 30 s, then a few are let through. Business refusals do not count as failures.
- **Short retries on reads only** (two, from 200 ms), never while the circuit is open. The creation of an invoice is never retried blindly.
- **The message is the retry unit.** When Sage X3 is unavailable, the Kafka listener rolls back and the error handler delivers the record again after 1 s, 2 s, 4 s… for up to 5 minutes, then parks it on `<topic>.dlt`.
- **Idempotent posting.** Before creating an invoice the connector looks it up by supplier and supplier reference, so a retry after a crash between the creation in Sage X3 and the local commit does not create a second document.
- Two kinds of failure: an outage (`X3UnavailableException`: no answer, 5xx, 429, refused credentials) is retried; a refusal (`X3RejectedException`: Sage X3 answered with diagnoses) is recorded, published as `invoice.posting-failed.v1` and sent to accounts payable.
- Automatic retries of the HTTP client are switched off, so that retries are decided in one place.

## Consequences

An outage of a few minutes is absorbed without anyone noticing. A longer one leaves messages on the dead-letter topics; replaying them is a manual step for now (see the runbook in the README). Metrics on the circuit breaker state are not exported yet: the transitions are logged.

The simulator can be taken down on demand (`PUT /simulator/chaos`) to watch this happen.
