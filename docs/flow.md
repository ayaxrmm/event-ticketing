# Business process: booking a ticket (choreographed saga)

## Success path

```mermaid
sequenceDiagram
    autonumber
    actor C as Customer
    participant GW as Gateway
    participant BK as booking-service
    participant EV as event-service
    participant K as Kafka
    participant PY as payment-service

    C->>GW: POST /api/v1/bookings {eventId, seatIds, paymentToken} + JWT
    GW->>BK: route (token checked, X-Correlation-Id set)
    BK->>EV: GET /events/{id}/seats/availability (REST, circuit breaker)
    EV-->>BK: allAvailable=true, total=100000 KZT
    BK->>BK: save Booking PENDING
    BK->>K: BookingCreated (booking-events)
    BK-->>C: 202 Accepted {id, status: PENDING}
    K->>EV: BookingCreated
    EV->>EV: seats AVAILABLE -> HELD (optimistic lock)
    EV->>K: SeatsHeld (seat-events)
    K->>PY: SeatsHeld
    PY->>PY: charge (simulated) -> COMPLETED
    PY->>K: PaymentCompleted (payment-events)
    K->>BK: PaymentCompleted
    BK->>BK: Booking CONFIRMED
    BK->>K: BookingConfirmed
    K->>EV: BookingConfirmed
    EV->>EV: seats HELD -> SOLD
```

## Failure path 1 — payment declined (compensation)

```mermaid
sequenceDiagram
    autonumber
    participant BK as booking-service
    participant EV as event-service
    participant K as Kafka
    participant PY as payment-service

    BK->>K: BookingCreated (paymentToken 4000000000000002)
    K->>EV: BookingCreated
    EV->>EV: seats -> HELD
    EV->>K: SeatsHeld
    K->>PY: SeatsHeld
    PY->>PY: card declined -> FAILED
    PY->>K: PaymentFailed
    K->>BK: PaymentFailed
    BK->>BK: Booking CANCELLED
    BK->>K: BookingCancelled (COMPENSATION)
    K->>EV: BookingCancelled
    EV->>EV: seats HELD -> AVAILABLE
```

## Failure path 2 — seat already taken

```mermaid
sequenceDiagram
    participant BK as booking-service
    participant EV as event-service
    participant K as Kafka
    BK->>K: BookingCreated (seat 5)
    K->>EV: BookingCreated
    EV->>EV: seat 5 is HELD by another booking -> BusinessRuleException
    EV->>K: SeatsHoldFailed
    K->>BK: SeatsHoldFailed
    BK->>BK: Booking CANCELLED (nothing to compensate)
```

## Customer cancels a CONFIRMED (paid) booking

```mermaid
sequenceDiagram
    participant BK as booking-service
    participant K as Kafka
    participant EV as event-service
    participant PY as payment-service
    BK->>BK: Booking CONFIRMED -> CANCELLED (owner or ADMIN)
    BK->>K: BookingCancelled
    K->>EV: BookingCancelled
    EV->>EV: seats SOLD -> AVAILABLE
    K->>PY: BookingCancelled
    PY->>PY: payment COMPLETED -> REFUNDED (only once per booking)
```

## Technical failures

* Malformed message → `ErrorHandlingDeserializer` → straight to `<topic>.DLT` (no retry).
* Exception in a listener (DB down, optimistic lock conflict) → 3 retries 1 s apart → `<topic>.DLT`.
* event-service down → booking-service circuit breaker opens → fallback, booking is not created.
