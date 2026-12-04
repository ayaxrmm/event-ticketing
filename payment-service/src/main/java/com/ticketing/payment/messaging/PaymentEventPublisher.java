package com.ticketing.payment.messaging;

import com.ticketing.common.event.DomainEvent;
import com.ticketing.common.event.PaymentCompleted;
import com.ticketing.common.event.PaymentFailed;
import com.ticketing.common.kafka.KafkaTopics;
import com.ticketing.payment.domain.Payment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.UUID;

/**
 * Sends the result of a payment to the payment-events topic.
 * The message key is the bookingId, so all events of one booking go to the same partition, in order.
 */
@Component
public class PaymentEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(PaymentEventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final Clock clock;

    public PaymentEventPublisher(KafkaTemplate<String, Object> kafkaTemplate, Clock clock) {
        this.kafkaTemplate = kafkaTemplate;
        this.clock = clock;
    }

    public void publishResult(Payment payment) {
        switch (payment.getStatus()) {
            case COMPLETED -> publish(new PaymentCompleted(UUID.randomUUID(), clock.instant(),
                    payment.getBookingId(), payment.getId(),
                    payment.getAmount().amount(), payment.getAmount().currency()));
            case FAILED -> publishFailed(payment.getBookingId(), payment.getFailureReason());
            default -> log.info("Payment {} is {}, no result to publish", payment.getId(), payment.getStatus());
        }
    }

    public void publishFailed(UUID bookingId, String reason) {
        publish(new PaymentFailed(UUID.randomUUID(), clock.instant(), bookingId, reason));
    }

    private void publish(DomainEvent event) {
        log.info("Publishing {} for booking {}", event.getClass().getSimpleName(), event.bookingId());
        kafkaTemplate.send(KafkaTopics.PAYMENT_EVENTS, event.key(), event).join();
    }
}
