package com.ticketing.booking.messaging;

import com.ticketing.common.event.DomainEvent;
import com.ticketing.common.kafka.KafkaTopics;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class BookingEventPublisher {

    private final KafkaTemplate<Object, Object> kafkaTemplate;

    public BookingEventPublisher(
            KafkaTemplate<Object, Object> kafkaTemplate) {

        this.kafkaTemplate = kafkaTemplate;
    }

    public void publish(DomainEvent event) {

        try {
            kafkaTemplate.send(
                    KafkaTopics.BOOKING_EVENTS,
                    event.key(),
                    event
            ).get(10, TimeUnit.SECONDS);

        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "Kafka publishing interrupted", ex);

        } catch (Exception ex) {
            throw new IllegalStateException(
                    "Cannot publish booking event", ex);
        }
    }
}