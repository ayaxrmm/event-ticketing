package com.ticketing.booking.application.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SeatAvailabilityResponse(
        Long eventId,
        String eventStatus,
        boolean allAvailable,
        BigDecimal totalAmount,
        String currency,
        List<SeatDetails> seats
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SeatDetails(
            Long id,
            BigDecimal price
    ) {
    }
}
