# Event catalog

The records in `libs/event-contracts` are the source of truth; this page describes them for readers who do not open the code.

All events share one envelope. The key of the Kafka record is the invoice id, so the events of one invoice are read in order by every consumer.

```json
{
  "eventId": "8f1c2c5e-5c1b-4a3e-9a0e-2f7f3c1d9b10",
  "eventType": "invoice.received",
  "version": 1,
  "occurredAt": "2026-12-16T09:14:03.512Z",
  "invoiceId": "0b6f9a4e-2d0e-4c55-8f3b-1c9a7e5d2f41",
  "correlationId": "c0a8017e-1d2b-4f00-9e3c-7b1f6d2a9c88",
  "payload": { }
}
```

- `eventId` is unique. Consumers record it in `processed_message` to ignore a redelivery.
- The Kafka record also carries an `eventType` header, so a consumer can route without parsing the body.
- A breaking change gets a new topic (`.v2`) published next to the old one until every consumer has moved.

## Invoice snapshot

Several events carry the invoice as intake read and validated it (`InvoiceSnapshot`).

| Field | Type | Note |
|---|---|---|
| supplierSiren, supplierName | string | seller |
| buyerSiren | string(9) | |
| invoiceNumber | string | the supplier's number |
| issueDate, dueDate | date | dueDate may be null |
| currency | string(3) | ISO 4217 |
| totalExclVat, totalVat, totalInclVat | decimal | two decimals |
| lines[] | | lineNumber, itemCode, description, quantity, unitNetPrice, lineNetAmount, vatRate, orderNumber, orderLineNumber |

## invoice.received.v1

Published by invoice-intake once an invoice is parsed, valid and not a duplicate.

| Field | Type |
|---|---|
| invoice | invoice snapshot |

## invoice.matched.v1

Published by invoice-matching when every line matches its order and receipt, or when the buyer accepted a dispute. It carries the invoice so that x3-connector can post it without calling another service.

| Field | Type | Note |
|---|---|---|
| invoice | invoice snapshot | |
| supplierCode | string | Sage X3 supplier code, taken from the order |
| buyerCode | string | buyer of the order |
| lines[] | | lineNumber, orderNumber, orderLineNumber |
| acceptedByBuyer | boolean | true when a dispute was accepted |

## invoice.disputed.v1

Published by invoice-matching when at least one check fails.

| Field | Type | Note |
|---|---|---|
| supplierSiren, invoiceNumber | string | |
| buyerCode | string | who must decide, used by notification |
| discrepancies[] | | lineNumber (null for a whole-invoice reason), kind, expected, actual, variancePercent, message |

Kinds: `PRICE_ABOVE_TOLERANCE`, `QUANTITY_ABOVE_RECEIVED`, `SUPPLIER_MISMATCH`, `ORDER_NOT_FOUND`, `ORDER_LINE_NOT_FOUND`, `NO_ORDER_REFERENCE`.

## invoice.posted.v1

Published by x3-connector once the purchase invoice exists in Sage X3.

| Field | Type |
|---|---|
| supplierSiren, invoiceNumber | string |
| x3DocumentNumber | string |
| postedAt | timestamp |

## invoice.posting-failed.v1

Published by x3-connector when Sage X3 refuses the document for a business reason. An outage is not a failure: the message is retried, then parked on the dead-letter topic.

| Field | Type |
|---|---|
| supplierSiren, invoiceNumber, buyerCode | string |
| reason | string |
| x3Message | string |

## Dead-letter topics

A message that still fails after the retries (1 s, doubling, for 5 minutes at most) goes to `<topic>.dlt` with the exception in its headers. Malformed JSON goes there at once.

Topics are declared by the services at startup (`MessagingAutoConfiguration`): 3 partitions by default, the same number for each dead-letter topic, and 14 days of retention for dead letters. The broker of the compose stack has automatic topic creation off. Replaying a dead letter is a manual step described in the runbook of the README.

## HTTP contract between services

invoice-matching reads purchase orders from x3-connector: `GET /internal/v1/purchase-orders/{number}`, answered with `PurchaseOrderView`. The example `contracts/http/purchase-order-CF26000123.json` is checked against the provider's real response in x3-connector's tests and served by WireMock in invoice-matching's tests, so both sides test against the same document.
