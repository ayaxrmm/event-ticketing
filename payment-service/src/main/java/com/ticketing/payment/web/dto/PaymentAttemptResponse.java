package com.ticketing.payment.web.dto;

import com.ticketing.payment.domain.AttemptOutcome;
import com.ticketing.payment.domain.AttemptType;

import java.time.Instant;

public record PaymentAttemptResponse(int number, AttemptType type, AttemptOutcome outcome,
                                     String provider, String message, Instant attemptedAt) {
}
