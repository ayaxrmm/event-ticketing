package com.ticketing.event.web.dto;

import com.ticketing.event.domain.SeatStatus;

import java.math.BigDecimal;

public record SeatResponse(Long id, String section, String row, int number, String label,
                           BigDecimal price, String currency, SeatStatus status) {
}
