package com.ticketing.booking.web.dto;

import com.ticketing.booking.domain.BookingItem;
import java.math.BigDecimal;

public record BookingItemResponse(
        Long id,
        Long seatId,
        BigDecimal price
) {
    public static BookingItemResponse from(BookingItem item) {
        return new BookingItemResponse(
                item.getId(),
                item.getSeatId(),
                item.getPrice()
        );
    }
}
