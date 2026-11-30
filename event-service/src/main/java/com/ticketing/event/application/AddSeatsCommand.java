package com.ticketing.event.application;

import java.math.BigDecimal;

public record AddSeatsCommand(String section, int rows, int seatsPerRow, BigDecimal price, String currency) {
}
