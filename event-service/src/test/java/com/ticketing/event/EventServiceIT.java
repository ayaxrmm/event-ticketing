package com.ticketing.event;

import com.ticketing.common.event.BookingCancelled;
import com.ticketing.common.event.BookingCreated;
import com.ticketing.common.kafka.KafkaTopics;
import com.ticketing.event.domain.SeatStatus;
import com.ticketing.event.persistence.EventRepository;
import com.ticketing.event.persistence.SeatRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
class EventServiceIT {
    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.6.1"));

    @Autowired
    EventRepository events;
    @Autowired
    SeatRepository seats;
    @Autowired
    KafkaTemplate<String, Object> kafkaTemplate;

    @Test
    void flywayCreatedSchemaAndSeedData() {
        assertThat(events.count()).isGreaterThanOrEqualTo(2);
        assertThat(seats.findByEvent(1L)).hasSize(120);
    }

    @Test
    void bookingCreatedHoldsSeats_andBookingCancelledReleasesThem() {
        UUID bookingId = UUID.randomUUID();
        List<Long> seatIds = List.of(1L, 2L);

        kafkaTemplate.send(KafkaTopics.BOOKING_EVENTS, bookingId.toString(),
                new BookingCreated(UUID.randomUUID(), Instant.now(), bookingId, 1L, UUID.randomUUID(),
                        seatIds, new BigDecimal("100000"), "KZT", "4242424242424242"));

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                assertThat(seats.findByEventAndIds(1L, seatIds))
                        .allMatch(s -> s.getStatus() == SeatStatus.HELD && bookingId.equals(s.getBookingId())));

        kafkaTemplate.send(KafkaTopics.BOOKING_EVENTS, bookingId.toString(),
                new BookingCancelled(UUID.randomUUID(), Instant.now(), bookingId, 1L, seatIds, "payment declined"));

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                assertThat(seats.findByEventAndIds(1L, seatIds))
                        .allMatch(s -> s.getStatus() == SeatStatus.AVAILABLE));
    }
}
