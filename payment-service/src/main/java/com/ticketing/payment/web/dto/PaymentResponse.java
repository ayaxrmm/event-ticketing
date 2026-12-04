package com.ticketing.payment.web.dto;

import com.ticketing.payment.domain.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * What the API returns for a payment. The JPA entity itself never leaves the service.
 */
public record PaymentResponse(UUID id, UUID bookingId, UUID userId, Long eventId,
                              BigDecimal amount, String currency, String cardLast4,
                              PaymentStatus status, String failureReason,
                              Instant createdAt, Instant updatedAt) {
}
