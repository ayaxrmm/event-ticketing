package com.ticketing.payment.messaging;

import com.ticketing.common.event.DomainEvent;
import com.ticketing.common.event.SeatsHeld;
import com.ticketing.common.kafka.KafkaTopics;
import com.ticketing.payment.application.ChargeCommand;
import com.ticketing.payment.application.PaymentProcessingService;
import com.ticketing.payment.domain.CardNumber;
import com.ticketing.payment.domain.Money;
import com.ticketing.payment.domain.Payment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Step of the saga owned by payment-service: SeatsHeld -> charge -> PaymentCompleted / PaymentFailed.
 * Other events of the seat-events topic (SeatsHoldFailed) are not ours and are ignored.
 */
@Component
public class SeatEventsListener {
    private static final Logger log = LoggerFactory.getLogger(SeatEventsListener.class);

    private final PaymentProcessingService processing;
    private final PaymentEventPublisher publisher;

    public SeatEventsListener(PaymentProcessingService processing, PaymentEventPublisher publisher) {
        this.processing = processing;
        this.publisher = publisher;
    }

    @KafkaListener(topics = KafkaTopics.SEAT_EVENTS, groupId = "payment-service")
    public void onSeatEvent(DomainEvent event) {
        switch (event) {
            case SeatsHeld e -> onSeatsHeld(e);
            default -> log.debug("Ignoring {}", event.getClass().getSimpleName());
        }
    }

    private void onSeatsHeld(SeatsHeld e) {
        CardNumber card;
        try {
            card = new CardNumber(e.paymentToken());
        } catch (IllegalArgumentException ex) {
            log.warn("Booking {} has an invalid payment token", e.bookingId());
            publisher.publishFailed(e.bookingId(), "Invalid payment token");
            return;
        }

        ChargeCommand command = new ChargeCommand(e.bookingId(), e.userId(), e.eventId(),
                Money.of(e.totalAmount(), e.currency()), card);
        Payment payment = processing.charge(command);
        publisher.publishResult(payment);
    }
}
