package com.ticketing.event.messaging;

import com.ticketing.common.event.DomainEvent;
import com.ticketing.common.kafka.KafkaTopics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class SeatEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(SeatEventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public SeatEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publish(DomainEvent event) {
        log.info("Publishing {} for booking {}", event.getClass().getSimpleName(), event.bookingId());

        kafkaTemplate.send(KafkaTopics.SEAT_EVENTS, event.key(), event).join();
    }
}
