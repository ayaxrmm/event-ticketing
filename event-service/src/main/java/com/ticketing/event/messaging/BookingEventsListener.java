package com.ticketing.event.messaging;

import com.ticketing.common.error.BusinessRuleException;
import com.ticketing.common.error.NotFoundException;
import com.ticketing.common.event.BookingCancelled;
import com.ticketing.common.event.BookingConfirmed;
import com.ticketing.common.event.BookingCreated;
import com.ticketing.common.event.DomainEvent;
import com.ticketing.common.event.SeatsHeld;
import com.ticketing.common.event.SeatsHoldFailed;
import com.ticketing.common.kafka.KafkaTopics;
import com.ticketing.event.application.SeatReservationService;
import com.ticketing.event.domain.Money;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class BookingEventsListener {
    private static final Logger log = LoggerFactory.getLogger(BookingEventsListener.class);

    private final SeatReservationService reservations;
    private final SeatEventPublisher publisher;

    public BookingEventsListener(SeatReservationService reservations, SeatEventPublisher publisher) {
        this.reservations = reservations;
        this.publisher = publisher;
    }

    @KafkaListener(topics = KafkaTopics.BOOKING_EVENTS, groupId = "event-service")
    public void onBookingEvent(DomainEvent event) {
        switch (event) {
            case BookingCreated e -> onBookingCreated(e);
            case BookingConfirmed e -> reservations.sell(e.bookingId(), e.eventId(), e.seatIds());
            case BookingCancelled e -> reservations.release(e.bookingId(), e.eventId(), e.seatIds());
            default -> log.debug("Ignoring {}", event.getClass().getSimpleName());
        }
    }

    private void onBookingCreated(BookingCreated e) {
        try {
            Money total = reservations.hold(e.bookingId(), e.eventId(), e.seatIds());
            publisher.publish(new SeatsHeld(UUID.randomUUID(), Instant.now(), e.bookingId(), e.eventId(),
                    e.userId(), e.seatIds(), total.amount(), total.currency(), e.paymentToken()));
        } catch (BusinessRuleException | NotFoundException ex) {
            log.warn("Cannot hold seats for booking {}: {}", e.bookingId(), ex.getMessage());
            publisher.publish(new SeatsHoldFailed(UUID.randomUUID(), Instant.now(),
                    e.bookingId(), e.eventId(), ex.getMessage()));
        }
    }
}
