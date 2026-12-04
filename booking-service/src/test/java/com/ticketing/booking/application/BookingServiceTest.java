package com.ticketing.booking.application;

import com.ticketing.booking.application.client.EventServiceClient;
import com.ticketing.booking.application.client.SeatAvailabilityResponse;
import com.ticketing.booking.domain.Booking;
import com.ticketing.booking.domain.BookingStatus;
import com.ticketing.booking.messaging.BookingEventPublisher;
import com.ticketing.booking.persistence.BookingRepository;
import com.ticketing.booking.web.dto.CreateBookingRequest;

import com.ticketing.common.error.BusinessRuleException;
import com.ticketing.common.error.ForbiddenException;
import com.ticketing.common.error.NotFoundException;
import com.ticketing.common.event.BookingCreated;
import com.ticketing.common.event.BookingCancelled;
import com.ticketing.common.security.CurrentUser;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingRepository repository;

    @Mock
    private EventServiceClient eventClient;

    @Mock
    private BookingEventPublisher publisher;

    private BookingService service;
    private SimpleMeterRegistry meterRegistry;
    private CurrentUser customer;

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();

        service = new BookingService(
                repository,
                eventClient,
                publisher,
                meterRegistry
        );

        customer = new CurrentUser(UUID.randomUUID(), false);
    }

    private CreateBookingRequest request() {
        return new CreateBookingRequest(
                1L,
                List.of(1L, 2L),
                "4242424242424242"
        );
    }

    private Booking booking() {
        return new Booking(
                customer.id(),
                1L,
                Map.of(
                        1L, new BigDecimal("30000.00"),
                        2L, new BigDecimal("50000.00")
                ),
                new BigDecimal("80000.00"),
                "KZT"
        );
    }

    @Test
    void shouldCreateBookingAndPublishEvent() {
        var availability = new SeatAvailabilityResponse(
                1L,
                "PUBLISHED",
                true,
                new BigDecimal("80000.00"),
                "KZT",
                List.of(
                        new SeatAvailabilityResponse.SeatDetails(
                                1L, new BigDecimal("30000.00")),
                        new SeatAvailabilityResponse.SeatDetails(
                                2L, new BigDecimal("50000.00"))
                )
        );

        when(eventClient.checkAvailability(
                1L, List.of(1L, 2L), "token"))
                .thenReturn(availability);

        var result = service.create(
                request(), customer, "token");

        assertNotNull(result);

        ArgumentCaptor<Booking> captor =
                ArgumentCaptor.forClass(Booking.class);

        verify(repository).saveAndFlush(captor.capture());
        verify(publisher).publish(any(BookingCreated.class));

        Booking saved = captor.getValue();

        assertEquals(BookingStatus.PENDING, saved.getStatus());
        assertEquals(2, saved.getItems().size());
        assertEquals(
                new BigDecimal("30000.00"),
                saved.getItems().get(0).getPrice()
        );
        assertEquals(
                new BigDecimal("50000.00"),
                saved.getItems().get(1).getPrice()
        );

        assertEquals(
                1.0,
                meterRegistry.get("ticketing.bookings.created")
                        .counter().count()
        );
    }

    @Test
    void shouldRejectUnavailableSeats() {
        when(eventClient.checkAvailability(
                1L, List.of(1L, 2L), "token"))
                .thenReturn(new SeatAvailabilityResponse(
                        1L, "PUBLISHED", false,
                        new BigDecimal("80000.00"),
                        "KZT", List.of()
                ));

        assertThrows(
                BusinessRuleException.class,
                () -> service.create(request(), customer, "token")
        );

        verifyNoInteractions(repository, publisher);

        assertEquals(
                0.0,
                meterRegistry.get("ticketing.bookings.created")
                        .counter().count()
        );
    }

    @Test
    void shouldRejectAccessToAnotherUsersBooking() {
        Booking booking = booking();

        when(repository.findById(booking.getId()))
                .thenReturn(Optional.of(booking));

        CurrentUser otherCustomer =
                new CurrentUser(UUID.randomUUID(), false);

        assertThrows(
                ForbiddenException.class,
                () -> service.getById(
                        booking.getId(), otherCustomer)
        );
    }

    @Test
    void shouldRejectMissingBooking() {
        UUID id = UUID.randomUUID();

        when(repository.findById(id))
                .thenReturn(Optional.empty());

        assertThrows(
                NotFoundException.class,
                () -> service.getById(id, customer)
        );
    }

    @Test
    void shouldCancelConfirmedBooking() {
        Booking booking = booking();
        booking.confirm(UUID.randomUUID());

        when(repository.findById(booking.getId()))
                .thenReturn(Optional.of(booking));

        service.cancel(booking.getId(), customer);

        assertEquals(
                BookingStatus.CANCELLED,
                booking.getStatus()
        );

        verify(repository).saveAndFlush(booking);
        verify(publisher).publish(any(BookingCancelled.class));
    }

    @Test
    void shouldRejectCancellationOfPendingBooking() {
        Booking booking = booking();

        when(repository.findById(booking.getId()))
                .thenReturn(Optional.of(booking));

        assertThrows(
                BusinessRuleException.class,
                () -> service.cancel(booking.getId(), customer)
        );

        verifyNoInteractions(publisher);
    }
}
