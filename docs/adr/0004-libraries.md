# ADR 0004 — Third-party libraries

| Library | Why |
|---|---|
| Spring Cloud Gateway | required API gateway (routing, filters) on WebFlux |
| Resilience4j (spring-cloud-starter-circuitbreaker-resilience4j) | circuit breaker + fallback for the REST call booking → event |
| springdoc-openapi | OpenAPI 3 docs for every service + Swagger UI aggregated in the gateway |
| Flyway | versioned SQL migrations, the only way the schema changes |
| Testcontainers | real PostgreSQL / Kafka in integration tests |
| Awaitility | waiting for asynchronous Kafka results in tests |
| Micrometer + Prometheus registry | metrics, including custom business metrics |
| Kafka UI (provectuslabs/kafka-ui, Docker only) | showing topics and DLT content during the demo |

No domain code generators are used. Mappers are hand-written (`*WebMapper`) to keep them easy to explain.
