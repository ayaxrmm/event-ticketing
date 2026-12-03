package com.ticketing.booking.application.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SeatAvailabilityResponse(
        Long eventId,
        String eventStatus,
        boolean allAvailable,
        BigDecimal totalAmount,
        String currency
) {
}