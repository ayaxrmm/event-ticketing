package com.ticketing.booking.messaging;

import com.ticketing.booking.domain.Booking;
import com.ticketing.booking.domain.BookingStatus;
import com.ticketing.booking.persistence.BookingRepository;
import com.ticketing.common.event.PaymentCompleted;
import com.ticketing.common.event.PaymentFailed;
import com.ticketing.common.kafka.KafkaTopics;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
class BookingSagaIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    static KafkaContainer kafka =
            new KafkaContainer(
                    DockerImageName.parse("apache/kafka:3.8.0")
            );

    @DynamicPropertySource
    static void kafkaProperties(DynamicPropertyRegistry registry) {
        registry.add(
                "spring.kafka.bootstrap-servers",
                kafka::getBootstrapServers
        );
    }

    @Autowired
    private BookingRepository repository;

    @Autowired
    private KafkaTemplate<Object, Object> kafkaTemplate;

    private Booking createBooking() {

        Booking booking = new Booking(
                UUID.randomUUID(),
                1L,
                java.util.Map.of(
                        1L, new BigDecimal("40000.00"),
                        2L, new BigDecimal("40000.00")
                ),
                new BigDecimal("80000.00"),
                "KZT"
        );

        return repository.saveAndFlush(booking);
    }

    @Test
    void successfulPaymentShouldConfirmBooking()
            throws Exception {

        Booking booking = createBooking();
        UUID paymentId = UUID.randomUUID();

        PaymentCompleted event = new PaymentCompleted(
                UUID.randomUUID(),
                Instant.now(),
                booking.getId(),
                paymentId,
                new BigDecimal("80000.00"),
                "KZT"
        );

        kafkaTemplate.send(
                KafkaTopics.PAYMENT_EVENTS,
                event.key(),
                event
        ).get(10, TimeUnit.SECONDS);

        await()
                .atMost(Duration.ofSeconds(30))
                .untilAsserted(() -> {

                    Booking updated = repository
                            .findById(booking.getId())
                            .orElseThrow();

                    assertEquals(
                            BookingStatus.CONFIRMED,
                            updated.getStatus());

                    assertEquals(
                            paymentId,
                            updated.getPaymentId());
                });
    }

    @Test
    void failedPaymentShouldCancelBooking()
            throws Exception {

        Booking booking = createBooking();

        PaymentFailed event = new PaymentFailed(
                UUID.randomUUID(),
                Instant.now(),
                booking.getId(),
                "Card declined"
        );

        kafkaTemplate.send(
                KafkaTopics.PAYMENT_EVENTS,
                event.key(),
                event
        ).get(10, TimeUnit.SECONDS);

        await()
                .atMost(Duration.ofSeconds(30))
                .untilAsserted(() -> {

                    Booking updated = repository
                            .findById(booking.getId())
                            .orElseThrow();

                    assertEquals(
                            BookingStatus.CANCELLED,
                            updated.getStatus());

                    assertEquals(
                            "PAYMENT_FAILED",
                            updated.getCancellationReason());
                });
    }
}