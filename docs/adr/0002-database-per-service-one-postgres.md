# ADR 0002 — Database per service in one PostgreSQL container

* Status: accepted
* Owner: C (platform)

## Context
Every service must own its data. Four PostgreSQL containers would slow down `docker compose up`
on student laptops (4 × RAM, 4 healthchecks).

## Decision
* One PostgreSQL 16 container, **four databases** (`identity_db`, `booking_db`, `event_db`, `payment_db`)
  and **four users**; each user owns only its database, `PUBLIC` access is revoked
  (`infra/init-databases.sh`).
* Each service has its own Flyway migrations (`ddl-auto=validate`), seed data in a separate migration.
* Credentials come from environment variables (`.env`, never committed).

## Consequences
+ Logical isolation is the same as with separate servers: a service cannot read another's tables.
+ Fast start-up, one healthcheck.
− One server is a shared failure point — acceptable for a course project; in production each service
  would get its own instance by changing only the JDBC URL.
