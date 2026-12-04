package com.ticketing.payment.messaging;

import com.ticketing.common.event.BookingCancelled;
import com.ticketing.common.event.DomainEvent;
import com.ticketing.common.kafka.KafkaTopics;
import com.ticketing.payment.application.PaymentProcessingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Listens to booking-events only for BookingCancelled: a paid booking that is cancelled gets a refund.
 */
@Component
public class BookingEventsListener {
    private static final Logger log = LoggerFactory.getLogger(BookingEventsListener.class);

    private final PaymentProcessingService processing;

    public BookingEventsListener(PaymentProcessingService processing) {
        this.processing = processing;
    }

    @KafkaListener(topics = KafkaTopics.BOOKING_EVENTS, groupId = "payment-service")
    public void onBookingEvent(DomainEvent event) {
        switch (event) {
            case BookingCancelled e -> processing.refundCancelledBooking(e.bookingId());
            default -> log.debug("Ignoring {}", event.getClass().getSimpleName());
        }
    }
}
