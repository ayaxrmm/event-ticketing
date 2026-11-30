package com.ticketing.common.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record BookingCreated(UUID messageId, Instant occurredAt,
                             UUID bookingId, Long eventId, UUID userId,
                             List<Long> seatIds, BigDecimal totalAmount, String currency,
                             String paymentToken)
        implements DomainEvent {
}
