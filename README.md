# Sage X3 Invoice Hub

[![CI](https://github.com/ZKR8000/sage-x3-invoice-hub/actions/workflows/ci.yml/badge.svg)](https://github.com/ZKR8000/sage-x3-invoice-hub/actions/workflows/ci.yml)

Supplier invoices in, purchase invoices in Sage X3 out. The hub reads an electronic invoice, checks it, matches it against the purchase order and the goods receipt, and posts it into Sage X3. When the price or the quantity does not match, the invoice is held and the buyer of the order is asked to accept or reject it.

Java 21 · Spring Boot 4.2 · Spring Cloud 2026.0 · Kafka · PostgreSQL · Keycloak · Resilience4j · Testcontainers · Docker Compose · GitHub Actions

All data is fictitious. Sage X3 is played by a simulator (see [Status](#status)).

## Why

Since 1 September 2026 every French company must be able to receive its supplier invoices electronically. The invoice now arrives as structured data, so its checks can be automated: the hub does the three-way match an accounts payable clerk does by hand, and only the exceptions reach a person.

## Architecture

```mermaid
flowchart LR
    C[Client] --> GW[api-gateway]
    GW --> IN[invoice-intake] & MA[invoice-matching] & XC[x3-connector] & NO[notification]
    IN -- invoice.received --> K{{Kafka}}
    K --> MA
    MA -- purchase order --> XC
    MA -- matched / disputed --> K
    K --> XC & NO
    XC -- posted / posting-failed --> K
    XC --> X3[(Sage X3<br>simulator)]
    NO --> SMTP[Mail]
```

| Service | Role |
|---|---|
| `edge/api-gateway` | Single entry point: checks the token, sets the correlation id, routes. Internal endpoints are not exposed. |
| `services/invoice-intake` | Reads UBL invoices (XXE-safe), checks totals and VAT to the cent, refuses duplicates. |
| `services/invoice-matching` | Three-way match: price tolerance, quantity received and not yet invoiced, supplier. Disputes and buyer decisions. |
| `services/x3-connector` | Anti-corruption layer: the only code that knows Sage X3. Circuit breaker, retries, idempotent posting. |
| `services/notification` | E-mails to buyers and accounts payable, stored before they are sent. |
| `tools/sage-x3-simulator` | Stands in for a Sage X3 folder: orders, suppliers, purchase invoices, with the checks Sage X3 makes and fault injection. |

What is worth reading first:

- [docs/architecture.md](docs/architecture.md): flows, rules, reliability, security, tests.
- [docs/adr](docs/adr): ten decisions and their price, from "why microservices at all" to the outbox, the anti-corruption layer and resilience toward Sage X3.
- [docs/events.md](docs/events.md): the event catalog and the contract between services.

## Engineering choices

- **Hexagonal services**: domain and use cases in plain Java, Spring and infrastructure in adapters; ArchUnit fails the build otherwise.
- **Transactional outbox** and **idempotent consumers**: no lost event, no event for a rolled-back change, redeliveries ignored.
- **Retries, then dead-letter topics**, with business errors told apart from outages.
- **Money** as `BigDecimal` with an explicit currency, rounded only where a rule says so.
- **Security**: Keycloak, JWT checked at the gateway and again in every service, client credentials between services, a buyer only decides on the invoices of their own orders.
- **Contracts as files**: the HTTP contract between matching and the connector, and the Sage X3 documents between the connector and the simulator, are JSON examples that both sides test against.
- **Observability**: correlation id across HTTP and Kafka, OpenTelemetry traces in Jaeger, health probes.
- **Quality gates**: format, Error Prone and a zero-warning policy fail the build; CodeQL on every push.

## Run it

Requirements: JDK 21 and Docker. Ports 8080, 8124, 8180, 8025, 16686 and 29092 must be free.

```bash
./mvnw -B -DskipTests package           # mvnw.cmd on Windows
docker compose up -d --build --wait     # a few minutes the first time: images are downloaded
demo/run-demo.sh                        # needs curl and jq
```

On Windows, without bash: `powershell -ExecutionPolicy Bypass -File demo\run-demo.ps1`.

The demo takes two invoices through the hub (output abridged):

```
== 1. FA-2026-0042, Cartonnages du Centre SA, order CF26000123
   matched against the order and the receipt
   posted in Sage X3
   Sage X3 document: FAF2611-000001
== 2. FI-2026-0107, Imprimerie Démo SARL, order CF26000124, price 12.90 instead of 12.40
   disputed: price above the 2 % tolerance
   - line 1: PRICE_ABOVE_TOLERANCE, 12.90 vs 12.40 (+4.03 %)
   buyer ACH02 e-mailed
== The buyer accepts the new price
   posted in Sage X3 after the decision
   Sage X3 document: FAF2611-000002
```

Then look at:

| What | Where | Login |
|---|---|---|
| API | `http://localhost:8080/api/v1/…` | bearer token from Keycloak |
| E-mails sent | http://localhost:8025 | |
| Traces | http://localhost:16686 | |
| Keycloak | http://localhost:8180 | admin / admin |

Demo users, all with the password `demo`: `ap.clerk`, `buyer.ach01`, `buyer.ach02`, `admin`. These and every other password in the repository are local demo values.

### Take Sage X3 down

```bash
curl -X PUT localhost:8124/simulator/chaos -H 'Content-Type: application/json' -d '{"failureRate":1.0,"latencyMs":0}'
# upload an invoice: it waits, the circuit breaker opens, nothing is lost
curl -X PUT localhost:8124/simulator/chaos -H 'Content-Type: application/json' -d '{"failureRate":0,"latencyMs":0}'
# within seconds the invoice is matched and posted
curl -X POST localhost:8124/simulator/reset   # back to the seed data
```

## Tests

```bash
./mvnw verify    # unit, slice, architecture tests; integration tests when Docker is running
```

153 unit, slice and architecture tests, and one Testcontainers integration test per service (PostgreSQL 17 and Kafka) that skips itself without Docker. CI runs everything, then starts the whole stack with Docker Compose and runs the demo scenario as the end-to-end test.

Quality gates, all in the build: Google Java Format (Spotless), Error Prone, zero compiler warnings, ArchUnit, JaCoCo reports. CodeQL scans the code and the workflows on GitHub, Dependabot keeps dependencies current.

## Runbook

**A message is on a dead-letter topic.** It failed for 5 minutes (Sage X3 down longer than that) or could not be read. Once the cause is fixed, replay it; consumers ignore what they have already processed.

```bash
docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 \
  --topic invoice.matched.v1.dlt --from-beginning --timeout-ms 5000 \
  --property print.key=true --property key.separator='|' > dlt.txt
docker compose exec -T kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 \
  --topic invoice.matched.v1 --property parse.key=true --property key.separator='|' < dlt.txt
```

**An invoice was refused by Sage X3.** `GET /api/v1/postings/{invoiceId}` gives the reason and the Sage X3 message; accounts payable received the same by e-mail.

## Status

- Sage X3 is simulated. The URL style (`/api1/x3/erp/{folder}/PORDER('…')`) and the field codes follow the Sage X3 REST API, but they have not been checked against a live folder: the representations the connector reads are kept as files in `libs/event-contracts/src/main/resources/contracts/x3` to be compared with a real one. Tax codes are configuration.
- Invoices are read in UBL 2.1. CII and Factur-X are not supported yet.
- Not done yet: business metrics, JSON logs, audience checks on tokens, a front end (the demo uses the password grant, which a real front end would replace with the authorization code flow), automated replay of dead letters.
- The split into four services is deliberate and discussed in ADR 1: for one team, a modular monolith with the same boundaries would be the simpler choice.

## En bref (FR)

Hub de factures fournisseurs pour Sage X3, en architecture microservices Spring Boot. Une facture électronique (UBL) est contrôlée (totaux et TVA au centime, doublons), rapprochée de la commande et de la réception (tolérance de prix de 2 %, quantités réceptionnées non facturées, fournisseur), puis comptabilisée dans Sage X3. En cas d'écart, l'acheteur de la commande reçoit un e-mail et accepte ou refuse la facture.

Points techniques : Kafka avec outbox transactionnelle et consommateurs idempotents, couche anti-corruption devant Sage X3 avec circuit breaker, Keycloak, architecture hexagonale vérifiée par ArchUnit, tests Testcontainers, scénario de bout en bout dans la CI. Toutes les données sont fictives et Sage X3 est remplacé par un simulateur.
