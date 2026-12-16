# Architecture

Sage X3 Invoice Hub receives supplier invoices, checks them, matches them against the purchase order and the goods receipt, and posts them into Sage X3. An invoice whose price or quantity does not match is held, and the buyer of the order is asked to accept or reject it.

Everything runs on fictitious data. Sage X3 is replaced by a simulator that answers in the URL and field style of its REST API and can be made slow or unavailable on purpose.

## Context

```mermaid
flowchart LR
    S[Supplier<br>via an approved e-invoicing platform] -->|UBL invoice| HUB
    AP[Accounts payable clerk] -->|API| HUB
    B[Buyer] -->|accepts or rejects disputes| HUB
    HUB[Sage X3 Invoice Hub] -->|purchase orders, receipts| X3[(Sage X3)]
    HUB -->|purchase invoices| X3
    HUB -->|e-mails| MAIL[Mail server]
```

The approved platform (plateforme agréée) is outside the scope: the hub starts where the platform hands over the invoice file. UBL 2.1 is read today; CII and Factur-X are not.

## Containers

```mermaid
flowchart TB
    GW[api-gateway<br>JWT, routing, correlation id]
    subgraph services
        IN[invoice-intake<br>parse, validate, deduplicate]
        MA[invoice-matching<br>three-way match, disputes]
        XC[x3-connector<br>anti-corruption layer]
        NO[notification<br>e-mails, store and forward]
    end
    K{{Kafka}}
    SIM[sage-x3-simulator]
    KC[Keycloak]
    DB1[(intake)]
    DB2[(matching)]
    DB3[(x3connector)]
    DB4[(notification)]

    GW --> IN & MA & XC & NO
    GW -. checks tokens .-> KC
    IN --> DB1
    MA --> DB2
    XC --> DB3
    NO --> DB4
    IN -- invoice.received --> K
    K --> MA
    MA -- REST, service token: purchase order --> XC
    MA -- invoice.matched / invoice.disputed --> K
    K --> XC
    XC -- invoice.posted / invoice.posting-failed --> K
    K --> MA & NO
    XC -- REST, Basic --> SIM
```

| Service | Owns | Exposes (through the gateway) | Publishes | Consumes |
|---|---|---|---|---|
| invoice-intake | invoices as received, their validation result | `POST /api/v1/invoices`, `GET /api/v1/invoices/{id}` | `invoice.received.v1` | |
| invoice-matching | match results, buyer decisions | `GET /api/v1/matches/{invoiceId}`, `POST /api/v1/matches/{invoiceId}/decision` | `invoice.matched.v1`, `invoice.disputed.v1` | `invoice.received.v1`, `invoice.posted.v1` |
| x3-connector | outcome of each posting | `GET /api/v1/postings/{invoiceId}`; internal: `GET /internal/v1/purchase-orders/{number}` | `invoice.posted.v1`, `invoice.posting-failed.v1` | `invoice.matched.v1` |
| notification | e-mails queued and sent | `GET /api/v1/notifications?invoiceId=` | | `invoice.disputed.v1`, `invoice.posting-failed.v1` |

Each service owns its database; no service reads another one's tables. Data crosses a service boundary only through an API or an event ([event catalog](events.md)). Internal endpoints have no route in the gateway.

## Main flow

```mermaid
sequenceDiagram
    participant P as Platform / AP clerk
    participant I as invoice-intake
    participant K as Kafka
    participant M as invoice-matching
    participant X as x3-connector
    participant S as Sage X3
    P->>I: POST /api/v1/invoices (UBL)
    I->>I: parse (XXE-safe), validate, check duplicate
    I->>I: store invoice + outbox row, one transaction
    I-->>P: 202 Accepted, Location
    I->>K: invoice.received.v1 (outbox relay)
    K->>M: invoice.received.v1
    M->>X: GET /internal/v1/purchase-orders/CF26000123
    X->>S: PORDER('CF26000123'), BPSUPPLIER('F0001')
    M->>M: three-way match
    M->>K: invoice.matched.v1 (invoice included)
    K->>X: invoice.matched.v1
    X->>S: PINVOICE lookup by supplier reference, then create
    X->>K: invoice.posted.v1
    K->>M: invoice.posted.v1 (status POSTED)
```

When a check fails, invoice-matching publishes `invoice.disputed.v1` with the reasons, notification e-mails the buyer of the order, and the buyer accepts (the invoice continues as matched) or rejects it.

## Matching rules

For each invoice line linked to a purchase order line:

- price: `(invoiced price − order price) × 100 / order price` must not exceed the tolerance (2 % by default, the rule of fiche L4G YAC-001). A price below the order price is accepted;
- quantity: the quantity invoiced, summed over the lines that point to the same order line, must not exceed the quantity received and not yet invoiced;
- the supplier of the invoice must be the supplier of the order;
- every referenced order and order line must exist.

invoice-intake has already checked, to the cent, that each line amount is quantity × price, that the totals are the sums of the lines and that VAT is the sum of VAT by rate. A line without an order reference is disputed. The tolerance is configuration.

## Reliability

- **Transactional outbox** in every service that publishes (ADR 3).
- **Idempotent consumers**: the event id is recorded in the transaction of the change it causes; a redelivered event is ignored.
- **Retries and dead letters**: a failing record is delivered again after 1 s, 2 s, 4 s… for up to 5 minutes, then parked on `<topic>.dlt`. Unreadable JSON goes there at once.
- **Sage X3 outages** (ADR 9): timeouts, a circuit breaker, short retries on reads, idempotent creation of the invoice.
- **E-mail outages** (ADR 10): notifications are stored, then sent with their own backoff.
- **Optimistic locking** on matches, so two decisions on the same dispute cannot both win.

## Security

- Keycloak issues JWTs; the gateway and every service validate them (ADR 7).
- Roles: `AP_CLERK` (uploads, reads), `BUYER` (decides disputes of their own orders, `buyer_code` claim), `ADMIN`, `SERVICE` (service accounts).
- invoice-matching calls x3-connector with a client credentials token; x3-connector calls Sage X3 with a service account whose password comes from the environment.
- Uploads: 5 MB limit, XML parsed with DOCTYPE and external entities disabled.
- Correlation ids from clients are kept only if they are 1 to 64 letters, digits or dashes.

## Observability

- Correlation id set by the gateway (`X-Correlation-Id`), carried in the event envelope and put in the logging context of every service.
- Traces with Micrometer Tracing and OpenTelemetry, exported over OTLP to Jaeger (`http://localhost:16686` in the compose stack).
- Health, liveness and readiness probes on `/actuator/health`.
- Not done yet: business metrics (invoices per status, Sage X3 latency) and JSON logs.

## Code structure of a service

Hexagonal: the domain does not depend on Spring, Kafka or JPA (ADR 5).

```
service/
  domain/        entities, value objects, rules (plain Java)
  application/   use cases, ports (interfaces), transactions
  adapter/in/    REST controllers, Kafka listeners, schedulers
  adapter/out/   JPA, outbox publisher, HTTP clients, SMTP
  config/        Spring wiring and typed properties
```

ArchUnit tests fail the build if a domain class imports Spring, JPA, Kafka or Jackson, or if the application layer knows an adapter.

Shared code lives in small libraries: `shared-kernel` (Money, Percentage, SIREN), `event-contracts` (events and the HTTP contract), `messaging` (outbox, idempotency, error handler, topic declarations), `service-web` (security, correlation id) and, for tests only, `test-support` (the ArchUnit rules and a Kafka topic reader).

## Testing

| Level | Tool | What |
|---|---|---|
| Unit | JUnit, AssertJ | matching, validation, money, retry schedules, message texts |
| Web slice | `@WebMvcTest`, Spring Security test | status codes, problem details, roles |
| Adapters | WireMock, GreenMail | HTTP clients against stubs, SMTP against a real server |
| Integration | Testcontainers (PostgreSQL 17, Kafka) | outbox, listeners, idempotency, one per service |
| Contract | shared JSON examples | matching ↔ x3-connector, x3-connector ↔ simulator |
| Architecture | ArchUnit | hexagonal rules |
| End to end | Docker Compose in CI | `demo/run-demo.sh`: one invoice posted, one disputed, accepted, posted |
| Static analysis | Error Prone, javac lint, CodeQL | bug patterns and warnings fail the build; security queries on GitHub |

Decisions and their reasons: [docs/adr](adr).
