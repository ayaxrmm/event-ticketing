package com.ticketing.event.application;

import com.ticketing.event.domain.EventStatus;
import com.ticketing.event.domain.Seat;

import java.util.List;

public record SeatAvailability(Long eventId, EventStatus eventStatus, List<Seat> seats, boolean allAvailable) {
}
