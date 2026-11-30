package com.ticketing.common.event;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import java.time.Instant;
import java.util.UUID;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = BookingCreated.class, name = "BookingCreated"),
        @JsonSubTypes.Type(value = BookingConfirmed.class, name = "BookingConfirmed"),
        @JsonSubTypes.Type(value = BookingCancelled.class, name = "BookingCancelled"),
        @JsonSubTypes.Type(value = SeatsHeld.class, name = "SeatsHeld"),
        @JsonSubTypes.Type(value = SeatsHoldFailed.class, name = "SeatsHoldFailed"),
        @JsonSubTypes.Type(value = PaymentCompleted.class, name = "PaymentCompleted"),
        @JsonSubTypes.Type(value = PaymentFailed.class, name = "PaymentFailed")
})
public sealed interface DomainEvent
        permits BookingCreated, BookingConfirmed, BookingCancelled,
        SeatsHeld, SeatsHoldFailed, PaymentCompleted, PaymentFailed {
    UUID messageId();

    Instant occurredAt();

    @JsonIgnore
    default String key() {
        return bookingId().toString();
    }

    UUID bookingId();
}
