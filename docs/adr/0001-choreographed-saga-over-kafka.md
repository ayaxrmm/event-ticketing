# ADR 0001 — Booking as a choreographed saga over Kafka

* Status: accepted
* Owners: B (integration), C (platform)

## Context
Booking a ticket changes state in three services: booking (booking), event (seats) and payment.
There is no distributed transaction between their databases. A failure (declined card, taken seat)
must undo earlier steps.

## Decision
* State changes travel as Kafka events; services react to each other's events (**choreography**),
  there is no central orchestrator.
* Three topics, one per producing context: `booking-events`, `seat-events`, `payment-events`.
* Message key = booking id, so all events of one booking stay in one partition, in order.
* Compensation: `PaymentFailed` → booking CANCELLED → `BookingCancelled` → seats released.
* Every consumer has a retry policy (3 × 1 s) and a dead-letter topic `<topic>.DLT`
  (`common/kafka/CommonKafkaConfig`). Malformed messages go to the DLT immediately.
* Events are JSON with a `"type"` field; the classes are Java records in `common` (one contract for all).
* Consumers are idempotent where it matters: holding / selling a seat twice for the same booking is a no-op.

## Consequences
+ Services stay independent; a slow payment does not block the HTTP request (booking returns PENDING).
+ Easy to add consumers (e.g. notifications) without touching producers.
− The flow is spread over services → we document it in `docs/flow.md` and trace it with the correlation id.
− Eventual consistency: right after `POST /bookings` the booking is PENDING.

## Alternatives
* Orchestrated saga in booking-service — more central logic, more coupling; not needed for 3 steps.
* Synchronous REST chain — one service down would fail the whole booking.
