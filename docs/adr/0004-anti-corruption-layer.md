# 4. One anti-corruption layer for Sage X3

Status: accepted

## Context

Sage X3 speaks in its own terms: PORDER, PORDERQ, PINVOICE, field codes such as POHNUM or NETPRI, statuses as numbers, and web services whose shape depends on the version and the folder.

## Decision

Only x3-connector knows Sage X3. It translates Sage X3 resources into the hub's own contract (`PurchaseOrderView`: order lines with ordered, received and already invoiced quantities) and the hub's purchase invoice back into Sage X3 fields. Other services never see a Sage X3 field name.

Tax codes are a typical case: Sage X3 expects the tax code of its folder, the hub knows VAT rates. The mapping is configuration of the connector, and a rate without a code is refused before Sage X3 is called.

## Consequences

A change of Sage X3 version, folder or web service touches one service. The connector is also where resilience to Sage X3 outages lives (ADR 9).

The Sage X3 representations the connector reads are kept as example documents in `libs/event-contracts/src/main/resources/contracts/x3`. The connector's tests are served these documents and the simulator's tests check that it answers with the same ones. Before a real folder is connected, they must be compared with the representations that folder publishes: field codes and the URL style follow Sage X3, but they were not checked against a live system.
