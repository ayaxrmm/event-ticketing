package com.ticketing.common.event;

import java.time.Instant;
import java.util.UUID;

public record PaymentFailed(UUID messageId, Instant occurredAt,
                            UUID bookingId, String reason)
        implements DomainEvent {
}
