# 8. Testing strategy

Status: accepted

## Decision

- Domain rules: unit tests, no Spring context.
- Adapters: slice tests and Testcontainers with real PostgreSQL and Kafka, never an in-memory substitute that behaves differently.
- Between services: the consumer side tests against WireMock stubs built from the same JSON fixtures the provider side checks its responses against. The same holds between x3-connector and the Sage X3 simulator.
- Architecture rules: ArchUnit, written once in `libs/test-support` and applied to every service.
- Static analysis: Error Prone at every compilation, with javac lint, and warnings fail the build. CodeQL runs on GitHub.
- One end-to-end test in CI: the whole stack in Docker Compose and `demo/run-demo.sh`, which takes one invoice to Sage X3 directly and one through a dispute and the buyer's decision.

## Consequences

The CI needs Docker; GitHub-hosted runners have it. Locally, unit and architecture tests run without Docker.
