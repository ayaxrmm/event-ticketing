package com.ticketing.payment.application;

import com.ticketing.payment.domain.CardNumber;
import com.ticketing.payment.domain.Money;

import java.util.UUID;

/**
 * Input of the "charge a booking" use case, built from the SeatsHeld event.
 */
public record ChargeCommand(UUID bookingId, UUID userId, Long eventId, Money amount, CardNumber card) {
}
