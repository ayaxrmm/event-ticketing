# Architecture — Event Ticketing

## 1. Bounded-context map

```mermaid
flowchart LR
    Client([Client / Front-end]) -->|HTTPS + JWT| GW[API Gateway<br/>Spring Cloud Gateway]
    GW --> ID[Identity context<br/>identity-service]
    GW --> BK[Booking context<br/>booking-service]
    GW --> EV[Event Catalog context<br/>event-service]
    GW --> PY[Payment context<br/>payment-service]

    BK -- "REST query: seat availability<br/>(RestClient + circuit breaker)" --> EV
    BK -- "booking-events" --> K[(Kafka)]
    K -- "booking-events" --> EV
    EV -- "seat-events" --> K
    K -- "seat-events" --> PY
    K -- "seat-events" --> BK
    PY -- "payment-events" --> K
    K -- "payment-events" --> BK

    ID --- DB1[(identity_db)]
    BK --- DB2[(booking_db)]
    EV --- DB3[(event_db)]
    PY --- DB4[(payment_db)]
```

| Context | Service | Owner | Owns (aggregate) | Relationship |
|---|---|---|---|---|
| Identity | identity-service | A | User, Role | **Upstream** for all: publishes the token contract (Open Host Service) |
| Booking | booking-service | B | Booking (+ items) | **Customer** of Event Catalog (REST), orchestrates nothing — reacts to events |
| Event Catalog | event-service | C | Event (+ seats) | **Supplier** to Booking (REST + seat-events) |
| Payment | payment-service | D | Payment (+ attempts) | **Conformist** to Booking/Seat events |

Rules: database per service, no service reads another service's tables, state changes travel as
Kafka events, only queries use REST.

## 2. Component diagram

```mermaid
flowchart TB
    subgraph docker-compose
      GW[gateway :8080 public]
      ID[identity-service]
      BK[booking-service]
      EV[event-service]
      PY[payment-service]
      PG[(PostgreSQL 16<br/>4 databases, 4 users)]
      KF[(Kafka 3.8 KRaft)]
      PR[Prometheus]
      KU[Kafka UI]
    end
    GW --> ID & BK & EV & PY
    ID & BK & EV & PY --> PG
    BK & EV & PY --> KF
    PR -. scrape /actuator/prometheus .-> GW & ID & BK & EV & PY
    KU --> KF
```

Inside each service (example: event-service):

```
web          EventController, SeatController, DTOs, EventWebMapper
  ↓
application  EventApplicationService, SeatReservationService   (@Transactional, ownership rule)
  ↓
domain       Event (aggregate root), Seat, Money, TimeRange     (business rules / invariants)
  ↓
persistence  EventRepository, SeatRepository, EventSpecifications
messaging    BookingEventsListener, SeatEventPublisher          (Kafka adapters)
```

## 3. Synchronous REST calls between services

| Caller | Callee | Endpoint | Why | Protection |
|---|---|---|---|---|
| booking-service | event-service | `GET /api/v1/events/{id}/seats/availability?seatIds=1,2` | check seats + price before creating a booking | RestClient connect 2s / read 3s, Resilience4j circuit breaker, fallback = 503 "catalog unavailable, try later" |

## 4. Kafka topics and events

All events extend `com.ticketing.common.event.DomainEvent` (JSON with a `"type"` field).
Message key = **booking id** → all events of one booking are in one partition, in order.
Every topic has a dead-letter topic `<topic>.DLT`; retry policy: 3 retries, 1 s apart.

| Topic | Event | Producer | Consumers |
|---|---|---|---|
| booking-events | BookingCreated | booking | event |
| booking-events | BookingConfirmed | booking | event |
| booking-events | BookingCancelled | booking | event (release seats), payment (refund if paid) |
| seat-events | SeatsHeld | event | payment, booking |
| seat-events | SeatsHoldFailed | event | booking |
| payment-events | PaymentCompleted | payment | booking |
| payment-events | PaymentFailed | payment | booking |

## 5. Security model

* identity-service issues HS256 JWT: `sub` = user id (UUID), `roles` = `["CUSTOMER" | "ORGANIZER" | "ADMIN"]`.
* gateway rejects missing / invalid tokens (401) before routing and forwards `Authorization`.
* every service validates the token again (`common/security/CommonSecurityConfig`).
* role rules with `@PreAuthorize`; ownership rules: an ORGANIZER manages only own events (event-service),
  a CUSTOMER sees / cancels only own bookings (booking-service).

## 6. Ubiquitous language (glossary)

| Term | Meaning |
|---|---|
| **Event** | Something people buy tickets for (concert, match, conference). Has a status: DRAFT → PUBLISHED → CANCELLED. |
| **Organizer** | User with role ORGANIZER who creates and owns events. |
| **Customer** | User with role CUSTOMER who books seats. |
| **Seat map** | All seats of an event, grouped into sections and rows. |
| **Seat** | One place: section + row + number, with a price. Status: AVAILABLE → HELD → SOLD. |
| **Hold** | Temporary reservation of seats for one booking while payment is in progress. |
| **Release** | Giving held seats back (compensation when payment fails or booking is cancelled). |
| **Booking** | A customer's request for seats of one event. PENDING → CONFIRMED / CANCELLED. |
| **Payment** | Simulated charge for a booking. COMPLETED / FAILED. |
| **Payment token** | Simulated card number. `4000000000000002` is always declined (demo failure path). |
| **Compensation** | Undoing an earlier step of the saga (release seats, cancel booking). |
| **Money** | Value object: amount + ISO currency (KZT). |
| **Time range** | Value object: start and end of an event, start < end. |
