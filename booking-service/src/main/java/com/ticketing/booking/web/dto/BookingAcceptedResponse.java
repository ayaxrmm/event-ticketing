package com.ticketing.booking.web.dto;

import com.ticketing.booking.domain.BookingStatus;

import java.util.UUID;

public record BookingAcceptedResponse(
        UUID id,
        BookingStatus status
) {
}