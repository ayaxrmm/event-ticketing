# Team

Domain: **Event ticketing** — events and seat maps, bookings, simulated payments.

| Member | Role | Owned service | Owned cross-cutting area |
|---|---|---|---|
| _Raimbek Ayaulym_ (team lead) | **C - Platform lead** | `event-service` (events, seat maps) | Maven parent + BOM, `common` module, API gateway, Dockerfiles, Docker Compose, CI |
| _Amanzholova Nazyken_ | A - Security lead | `identity-service` (users, roles, tokens) | JWT issuing and validation, gateway auth filter, role and ownership rules in all services |
| _Gazhbek Aruzhan_ | B - Integration lead | `booking-service` (bookings) | Kafka topics and event contracts, the business flow and its compensation, dead-letter handling |
| _Kassymbay Nazym_ | D - Quality lead | `payment-service` (simulated payments) | Testcontainers setup, Actuator + Prometheus metrics, logging format |

## Working agreement

* `main` is protected: changes only through pull requests with **1 approval** from another member.
* Branch names: `feature/<service>-<topic>`, e.g. `feature/booking-saga`.
* Everyone reviews at least one PR of every other member, with real comments.
* Each owner writes at least 80 % of the code of their service.
* Reused SIS code is marked in the commit message: `reuse(SIS3): error handler`.
