package com.ticketing.payment;

import com.ticketing.common.event.BookingCancelled;
import com.ticketing.common.event.SeatsHeld;
import com.ticketing.common.kafka.KafkaTopics;
import com.ticketing.payment.domain.Payment;
import com.ticketing.payment.domain.PaymentStatus;
import com.ticketing.payment.persistence.PaymentRepository;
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

/**
 * Integration test: the whole service with a real PostgreSQL and a real Kafka in Docker (Testcontainers).
 * It checks the Flyway migrations, the JPA mapping and the Kafka listeners together.
 */
@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
class PaymentServiceIT {
    private static final UUID CUSTOMER = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.6.1"));

    @Autowired
    PaymentRepository payments;
    @Autowired
    KafkaTemplate<String, Object> kafkaTemplate;

    @Test
    void flywayCreatedSchemaAndSeedData() {
        assertThat(payments.count()).isGreaterThanOrEqualTo(2);
        assertThat(payments.totalsByStatus()).isNotEmpty();
    }

    @Test
    void seatsHeldWithGoodCardCompletesPayment_andBookingCancelledRefundsIt() {
        UUID bookingId = UUID.randomUUID();
        sendSeatsHeld(bookingId, "4242424242424242");

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                assertThat(payments.findByBookingId(bookingId))
                        .hasValueSatisfying(p -> assertThat(p.getStatus()).isEqualTo(PaymentStatus.COMPLETED)));

        kafkaTemplate.send(KafkaTopics.BOOKING_EVENTS, bookingId.toString(),
                new BookingCancelled(UUID.randomUUID(), Instant.now(), bookingId, 1L, List.of(1L, 2L), "cancelled by customer"));

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                assertThat(payments.findByBookingId(bookingId))
                        .hasValueSatisfying(p -> assertThat(p.getStatus()).isEqualTo(PaymentStatus.REFUNDED)));
    }

    @Test
    void seatsHeldWithDeclinedCardFailsPayment() {
        UUID bookingId = UUID.randomUUID();
        sendSeatsHeld(bookingId, "4000000000000002");

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                assertThat(payments.findByBookingId(bookingId)).hasValueSatisfying(p -> {
                    assertThat(p.getStatus()).isEqualTo(PaymentStatus.FAILED);
                    assertThat(p.getCardLast4()).isEqualTo("0002");
                }));
    }

    @Test
    void sameSeatsHeldTwiceCreatesOnlyOnePayment() {
        UUID bookingId = UUID.randomUUID();
        sendSeatsHeld(bookingId, "4242424242424242");
        sendSeatsHeld(bookingId, "4242424242424242");

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                assertThat(payments.findByBookingId(bookingId)).isPresent());
        await().during(Duration.ofSeconds(3)).atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                assertThat(payments.findAll()).filteredOn(p -> p.getBookingId().equals(bookingId)).hasSize(1));

        Payment payment = payments.findWithAttemptsById(payments.findByBookingId(bookingId).orElseThrow().getId())
                .orElseThrow();
        assertThat(payment.getAttempts()).hasSize(1);
    }

    private void sendSeatsHeld(UUID bookingId, String card) {
        kafkaTemplate.send(KafkaTopics.SEAT_EVENTS, bookingId.toString(),
                new SeatsHeld(UUID.randomUUID(), Instant.now(), bookingId, 1L, CUSTOMER,
                        List.of(1L, 2L), new BigDecimal("100000"), "KZT", card));
    }
}
