package com.ticketing.common.event;

import java.time.Instant;
import java.util.UUID;

public record SeatsHoldFailed(UUID messageId, Instant occurredAt,
                              UUID bookingId, Long eventId, String reason)
        implements DomainEvent {
}
