package com.ticketing.common.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentCompleted(UUID messageId, Instant occurredAt,
                               UUID bookingId, UUID paymentId, BigDecimal amount, String currency)
        implements DomainEvent {
}
