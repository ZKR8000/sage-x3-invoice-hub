# 5. Hexagonal structure inside each service

Status: accepted

## Decision

Domain and use cases are plain Java; Spring, JPA, Kafka and HTTP live in adapters behind ports. ArchUnit tests enforce it.

## Consequences

The matching rules are tested in milliseconds without a container. Mapping code between the domain and the JPA entities is written by hand; it is the price of keeping the domain free of persistence annotations.
