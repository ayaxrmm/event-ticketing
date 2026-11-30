package com.ticketing.common.event;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record BookingCancelled(UUID messageId, Instant occurredAt,
                               UUID bookingId, Long eventId, List<Long> seatIds, String reason)
        implements DomainEvent {
}
