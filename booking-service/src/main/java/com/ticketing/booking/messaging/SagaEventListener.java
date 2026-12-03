package com.ticketing.booking.messaging;

import com.ticketing.booking.domain.Booking;
import com.ticketing.booking.domain.BookingStatus;
import com.ticketing.booking.persistence.BookingRepository;
import com.ticketing.common.event.*;
import com.ticketing.common.kafka.KafkaTopics;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Component
public class SagaEventListener {

    private static final Logger log =
            LoggerFactory.getLogger(SagaEventListener.class);

    private final BookingRepository repository;
    private final BookingEventPublisher publisher;

    public SagaEventListener(
            BookingRepository repository,
            BookingEventPublisher publisher) {

        this.repository = repository;
        this.publisher = publisher;
    }

    @KafkaListener(
            topics = KafkaTopics.PAYMENT_EVENTS,
            groupId = "booking-service"
    )
    @Transactional
    public void onPaymentEvent(DomainEvent event) {

        switch (event) {

            case PaymentCompleted e ->
                    handlePaymentCompleted(e);

            case PaymentFailed e ->
                    handlePaymentFailed(e);

            default ->
                    log.debug("Ignoring payment event");
        }
    }

    @KafkaListener(
            topics = KafkaTopics.SEAT_EVENTS,
            groupId = "booking-service"
    )
    @Transactional
    public void onSeatEvent(DomainEvent event) {

        switch (event) {

            case SeatsHoldFailed e ->
                    handleSeatsHoldFailed(e);

            case SeatsHeld e ->
                    log.info("Seats held for booking {}",
                            e.bookingId());

            default ->
                    log.debug("Ignoring seat event");
        }
    }

    private void handlePaymentCompleted(
            PaymentCompleted event) {

        Booking booking = findBooking(event.bookingId());

        if (booking.getStatus() == BookingStatus.CANCELLED) {

            publishCancellation(
                    booking, "LATE_PAYMENT_COMPENSATION");

            return;
        }

        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            return;
        }

        if (booking.getTotalAmount()
                .compareTo(event.amount()) != 0
                || !booking.getCurrency()
                .equals(event.currency())) {

            booking.cancel("PAYMENT_AMOUNT_MISMATCH");

            repository.saveAndFlush(booking);

            publishCancellation(
                    booking, "PAYMENT_AMOUNT_MISMATCH");

            return;
        }

        booking.confirm(event.paymentId());

        repository.saveAndFlush(booking);

        publisher.publish(new BookingConfirmed(
                UUID.randomUUID(),
                Instant.now(),
                booking.getId(),
                booking.getEventId(),
                booking.getSeatIds()
        ));

        log.info("Booking {} confirmed",
                booking.getId());
    }

    private void handlePaymentFailed(
            PaymentFailed event) {

        Booking booking = findBooking(event.bookingId());

        if (booking.getStatus() != BookingStatus.PENDING) {
            return;
        }

        booking.cancel("PAYMENT_FAILED");

        repository.saveAndFlush(booking);

        publishCancellation(booking, "COMPENSATION");

        log.info("Booking {} cancelled: payment failed",
                booking.getId());
    }

    private void handleSeatsHoldFailed(
            SeatsHoldFailed event) {

        Booking booking = findBooking(event.bookingId());

        if (booking.getStatus() != BookingStatus.PENDING) {
            return;
        }

        booking.cancel("SEATS_HOLD_FAILED");

        repository.saveAndFlush(booking);

        log.info("Booking {} cancelled: seats unavailable",
                booking.getId());
    }

    private void publishCancellation(
            Booking booking, String reason) {

        publisher.publish(new BookingCancelled(
                UUID.randomUUID(),
                Instant.now(),
                booking.getId(),
                booking.getEventId(),
                booking.getSeatIds(),
                reason
        ));
    }

    private Booking findBooking(UUID id) {

        return repository.findById(id)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Booking not found: " + id));
    }
}