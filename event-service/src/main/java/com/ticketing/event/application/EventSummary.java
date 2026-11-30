package com.ticketing.event.application;

import com.ticketing.event.domain.Event;

public record EventSummary(Event event, long availableSeats) {
}
