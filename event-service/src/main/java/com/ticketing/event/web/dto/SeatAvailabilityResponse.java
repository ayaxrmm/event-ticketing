package com.ticketing.event.web.dto;

import com.ticketing.event.domain.EventStatus;

import java.math.BigDecimal;
import java.util.List;

public record SeatAvailabilityResponse(Long eventId, EventStatus eventStatus, boolean allAvailable,
                                       BigDecimal totalAmount, String currency, List<SeatResponse> seats) {
}
