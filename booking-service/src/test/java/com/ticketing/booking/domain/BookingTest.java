package com.ticketing.booking.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class BookingTest {

    private Booking booking;
    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();

        booking = new Booking(
                userId,
                1L,
                java.util.Map.of(
                        1L, new BigDecimal("40000.00"),
                        2L, new BigDecimal("40000.00")
                ),
                new BigDecimal("80000.00"),
                "KZT"
        );
    }

    @Test
    void newBookingShouldBePending() {
        assertNotNull(booking.getId());
        assertEquals(BookingStatus.PENDING,
                booking.getStatus());
        assertEquals(userId, booking.getUserId());
        assertEquals(1L, booking.getEventId());
        assertEquals(List.of(1L, 2L),
                booking.getSeatIds());
        assertEquals(new BigDecimal("80000.00"),
                booking.getTotalAmount());
        assertEquals("KZT", booking.getCurrency());
        assertNotNull(booking.getCreatedAt());
    }

    @Test
    void successfulPaymentShouldConfirmBooking() {
        UUID paymentId = UUID.randomUUID();

        booking.confirm(paymentId);

        assertEquals(BookingStatus.CONFIRMED,
                booking.getStatus());
        assertEquals(paymentId,
                booking.getPaymentId());
    }

    @Test
    void failedPaymentShouldCancelBooking() {
        booking.cancel("PAYMENT_FAILED");

        assertEquals(BookingStatus.CANCELLED,
                booking.getStatus());
        assertEquals("PAYMENT_FAILED",
                booking.getCancellationReason());
    }

    @Test
    void confirmedBookingCanBeCancelled() {
        booking.confirm(UUID.randomUUID());

        booking.cancel("CUSTOMER_CANCELLED");

        assertEquals(BookingStatus.CANCELLED,
                booking.getStatus());
        assertEquals("CUSTOMER_CANCELLED",
                booking.getCancellationReason());
    }

    @Test
    void cancelledBookingCannotBeConfirmed() {
        booking.cancel("PAYMENT_FAILED");

        assertThrows(
                IllegalStateException.class,
                () -> booking.confirm(UUID.randomUUID())
        );
    }

    @Test
    void confirmedBookingCannotBeConfirmedAgain() {
        booking.confirm(UUID.randomUUID());

        assertThrows(
                IllegalStateException.class,
                () -> booking.confirm(UUID.randomUUID())
        );
    }

    @Test
    void repeatedCancellationShouldNotChangeReason() {
        booking.cancel("PAYMENT_FAILED");
        booking.cancel("ANOTHER_REASON");

        assertEquals(BookingStatus.CANCELLED,
                booking.getStatus());

        assertEquals("PAYMENT_FAILED",
                booking.getCancellationReason());
    }
}