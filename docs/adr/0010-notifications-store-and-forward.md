# 10. Notifications are stored, then sent

Status: accepted

## Context

A dispute must reach the buyer even if the mail server is down for an hour. Sending the e-mail inside the Kafka listener would tie the consumer to the mail server: an outage would block the partition and push events to the dead-letter topic.

## Decision

The listener only stores the notification (recipient, subject, body) in the same transaction as the idempotency mark. A scheduled dispatcher sends what is due, in small batches locked with `FOR UPDATE SKIP LOCKED` so that several instances can run. A failure waits 1 minute, then twice as long each time up to 1 hour; after 8 attempts the notification is abandoned and logged as an error. Each notification of an invoice can be read with `GET /api/v1/notifications?invoiceId=…`.

Buyer addresses come from configuration behind a `RecipientDirectory` port. A dispute for a buyer without an address goes to accounts payable with a note.

## Consequences

The Kafka consumer never waits for SMTP. An e-mail may be sent twice if the process stops between the send and the commit: acceptable for a reminder, and the subject names the invoice.
