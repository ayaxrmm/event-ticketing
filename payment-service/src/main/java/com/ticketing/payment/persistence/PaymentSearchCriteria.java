package com.ticketing.payment.persistence;

import com.ticketing.payment.domain.PaymentStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * Filters of the payment search. Every field is optional: null means "do not filter by it".
 */
public record PaymentSearchCriteria(PaymentStatus status, UUID userId, UUID bookingId,
                                    Long eventId, Instant from, Instant to) {

    public PaymentSearchCriteria withUserId(UUID userId) {
        return new PaymentSearchCriteria(status, userId, bookingId, eventId, from, to);
    }
}
