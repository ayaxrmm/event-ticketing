package com.ticketing.booking.persistence;

import com.ticketing.booking.domain.Booking;
import com.ticketing.booking.domain.BookingStatus;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@Testcontainers
@ActiveProfiles("test")
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class BookingRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private BookingRepository repository;

    private Booking createBooking(UUID userId) {
        return new Booking(
                userId,
                1L,
                java.util.Map.of(
                        1L, new BigDecimal("40000.00"),
                        2L, new BigDecimal("40000.00")
                ),
                new BigDecimal("80000.00"),
                "KZT"
        );
    }

    @Test
    void shouldSaveAndFindBooking() {

        Booking booking =
                repository.saveAndFlush(
                        createBooking(UUID.randomUUID()));

        Booking found = repository.findById(
                booking.getId()).orElseThrow();

        assertEquals(booking.getId(), found.getId());
        assertEquals(BookingStatus.PENDING, found.getStatus());
        assertEquals(List.of(1L, 2L), found.getSeatIds());
    }

    @Test
    void shouldFindBookingsByUserId() {

        UUID userId = UUID.randomUUID();

        repository.saveAndFlush(createBooking(userId));

        repository.saveAndFlush(
                createBooking(UUID.randomUUID()));

        List<Booking> bookings =
                repository.findByUserIdOrderByCreatedAtDesc(
                        userId);

        assertEquals(1, bookings.size());
        assertEquals(userId, bookings.getFirst().getUserId());
    }

    @Test
    void shouldUpdateBookingStatus() {

        Booking booking = repository.saveAndFlush(
                createBooking(UUID.randomUUID()));

        UUID paymentId = UUID.randomUUID();

        booking.confirm(paymentId);

        repository.saveAndFlush(booking);

        Booking updated = repository.findById(
                booking.getId()).orElseThrow();

        assertEquals(
                BookingStatus.CONFIRMED,
                updated.getStatus());

        assertEquals(paymentId, updated.getPaymentId());
    }
}