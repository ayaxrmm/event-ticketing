package com.ticketing.booking.messaging;

import com.ticketing.booking.domain.Booking;
import com.ticketing.booking.domain.BookingStatus;
import com.ticketing.booking.persistence.BookingRepository;
import com.ticketing.common.event.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SagaEventListenerTest {

    @Mock
    private BookingRepository repository;

    @Mock
    private BookingEventPublisher publisher;

    private SagaEventListener listener;
    private Booking booking;

    @BeforeEach
    void setUp() {
        listener = new SagaEventListener(
                repository, publisher);

        booking = new Booking(
                UUID.randomUUID(),
                1L,
                java.util.Map.of(
                        1L, new BigDecimal("40000.00"),
                        2L, new BigDecimal("40000.00")
                ),
                new BigDecimal("80000.00"),
                "KZT"
        );

        when(repository.findById(booking.getId()))
                .thenReturn(Optional.of(booking));
    }

    @Test
    void paymentCompletedShouldConfirmBooking() {

        UUID paymentId = UUID.randomUUID();

        listener.onPaymentEvent(new PaymentCompleted(
                UUID.randomUUID(),
                Instant.now(),
                booking.getId(),
                paymentId,
                new BigDecimal("80000.00"),
                "KZT"
        ));

        assertEquals(BookingStatus.CONFIRMED,
                booking.getStatus());

        assertEquals(paymentId,
                booking.getPaymentId());

        verify(repository).saveAndFlush(booking);

        verify(publisher).publish(
                any(BookingConfirmed.class));
    }

    @Test
    void paymentFailedShouldTriggerCompensation() {

        listener.onPaymentEvent(new PaymentFailed(
                UUID.randomUUID(),
                Instant.now(),
                booking.getId(),
                "Card declined"
        ));

        assertEquals(BookingStatus.CANCELLED,
                booking.getStatus());

        verify(repository).saveAndFlush(booking);

        verify(publisher).publish(
                any(BookingCancelled.class));
    }

    @Test
    void seatsHoldFailedShouldCancelWithoutCompensation() {

        listener.onSeatEvent(new SeatsHoldFailed(
                UUID.randomUUID(),
                Instant.now(),
                booking.getId(),
                booking.getEventId(),
                "Seats unavailable"
        ));

        assertEquals(BookingStatus.CANCELLED,
                booking.getStatus());

        verify(repository).saveAndFlush(booking);

        verifyNoInteractions(publisher);
    }

    @Test
    void duplicatePaymentCompletedShouldBeIgnored() {

        UUID paymentId = UUID.randomUUID();

        PaymentCompleted event = new PaymentCompleted(
                UUID.randomUUID(),
                Instant.now(),
                booking.getId(),
                paymentId,
                new BigDecimal("80000.00"),
                "KZT"
        );

        listener.onPaymentEvent(event);
        listener.onPaymentEvent(event);

        assertEquals(BookingStatus.CONFIRMED,
                booking.getStatus());

        verify(publisher, times(1))
                .publish(any(BookingConfirmed.class));
    }

    @Test
    void incorrectPaymentAmountShouldCancelBooking() {

        listener.onPaymentEvent(new PaymentCompleted(
                UUID.randomUUID(),
                Instant.now(),
                booking.getId(),
                UUID.randomUUID(),
                new BigDecimal("100.00"),
                "KZT"
        ));

        assertEquals(BookingStatus.CANCELLED,
                booking.getStatus());

        assertEquals("PAYMENT_AMOUNT_MISMATCH",
                booking.getCancellationReason());

        verify(publisher).publish(
                any(BookingCancelled.class));
    }

    @Test
    void latePaymentShouldTriggerCompensation() {

        booking.cancel("PAYMENT_FAILED");

        listener.onPaymentEvent(new PaymentCompleted(
                UUID.randomUUID(),
                Instant.now(),
                booking.getId(),
                UUID.randomUUID(),
                new BigDecimal("80000.00"),
                "KZT"
        ));

        assertEquals(BookingStatus.CANCELLED,
                booking.getStatus());

        verify(publisher).publish(
                any(BookingCancelled.class));
    }
}