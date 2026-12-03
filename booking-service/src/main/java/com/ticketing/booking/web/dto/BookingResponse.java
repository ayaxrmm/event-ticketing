package com.ticketing.booking.web.dto;

import com.ticketing.booking.domain.Booking;
import com.ticketing.booking.domain.BookingStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record BookingResponse(

        UUID id,
        UUID userId,
        Long eventId,
        List<Long> seatIds,
        BigDecimal totalAmount,
        String currency,
        BookingStatus status,
        UUID paymentId,
        String cancellationReason,
        Instant createdAt,
        Instant updatedAt

) {

    public static BookingResponse from(Booking booking) {

        return new BookingResponse(
                booking.getId(),
                booking.getUserId(),
                booking.getEventId(),
                booking.getSeatIds(),
                booking.getTotalAmount(),
                booking.getCurrency(),
                booking.getStatus(),
                booking.getPaymentId(),
                booking.getCancellationReason(),
                booking.getCreatedAt(),
                booking.getUpdatedAt()
        );
    }
}