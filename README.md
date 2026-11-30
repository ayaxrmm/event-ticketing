# Event Ticketing - microservices on Spring Boot

Endterm group project (Backend Framework. Spring). Customers browse events, book seats and pay
(simulated); organizers create events with seat maps.

**Stack:** Java 21, Spring Boot 3.3, Spring Cloud Gateway, PostgreSQL 16, Apache Kafka 3.8 (KRaft),
Flyway, Resilience4j, springdoc-openapi, Testcontainers, Micrometer + Prometheus, Docker Compose.

## Run it (from a fresh clone)

Requirements: Docker Desktop (Compose v2). Nothing else.

```bash
git clone <repo-url> && cd event-ticketing
cp .env.example .env
docker compose up --build
```

First build takes a few minutes (Maven downloads dependencies inside Docker). Wait until
`docker compose ps` shows every container as **healthy**.

## URLs

| What | URL |
|---|---|
| API gateway (the only entry point) | http://localhost:8080 |
| Aggregated Swagger UI (all 4 services) | http://localhost:8080/swagger-ui.html |
| Prometheus | http://localhost:9090 (try `ticketing_seats_held_total`) |
| Kafka UI (topics, `.DLT` topics) | http://localhost:8090 |
| Gateway health | http://localhost:8080/actuator/health |

## Demo users

| Email | Password | Role |
|---|---|---|
| admin@ticketing.kz | Admin123! | ADMIN |
| organizer@ticketing.kz | Organizer123! | ORGANIZER (owns seeded events, id `22222222-2222-2222-2222-222222222222`) |
| customer@ticketing.kz | Customer123! | CUSTOMER |

Demo card numbers (`paymentToken`): `4242424242424242` — succeeds, `4000000000000002` — always declined.

## Demo scenario

Open `http/demo.http` in IntelliJ IDEA (environment `local`) and run the requests top to bottom:
401 → register → login → 403 → create / publish event → booking success → booking failure with compensation.

Other demo steps:

```bash
# circuit breaker: stop event-service, create a booking -> fallback; start it again -> recovery
docker compose stop event-service
docker compose start event-service

# dead-letter topic: send a malformed message, it appears in booking-events.DLT
./scripts/send-malformed-event.sh
```

## Repository layout

```
pom.xml               parent POM + BOM (Spring Boot, Spring Cloud, springdoc versions)
common/               error format (ProblemDetail), event classes, JWT validation, Kafka DLT config, correlation id
gateway/              Spring Cloud Gateway: routing, JWT check, CORS, correlation id, aggregated Swagger
identity-service/     users, roles, login, JWT issuing                       (A)
booking-service/      bookings, the saga, circuit breaker                    (B)
event-service/        events and seat maps                                   (C)
payment-service/      simulated payments                                     (D)
infra/                prometheus.yml, init-databases.sh (database per service)
docs/                 architecture.md, flow.md, adr/
http/                 request collection for the demo
scripts/              dev-token.sh, send-malformed-event.sh
docker-compose.yml    the whole system
```

## Build and test

```bash
mvn verify        # unit + @WebMvcTest + Testcontainers integration tests (Docker must be running)
```

## Ports (dev profile, running from the IDE)

| Service | Port |
|---|---|
| gateway | 8080 |
| identity-service | 8081 |
| booking-service | 8082 |
| event-service | 8083 |
| payment-service | 8084 |

In Docker every service listens on 8080 inside its container and only the gateway is published.

## Attribution

No code was copied from public repositories. Libraries used are listed in `docs/adr/0004-libraries.md`.
