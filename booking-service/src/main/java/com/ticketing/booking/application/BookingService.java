package com.ticketing.booking.application;

import com.ticketing.booking.application.client.EventServiceClient;
import com.ticketing.booking.domain.Booking;
import com.ticketing.booking.domain.BookingStatus;
import com.ticketing.booking.messaging.BookingEventPublisher;
import com.ticketing.booking.persistence.BookingRepository;
import com.ticketing.booking.web.dto.BookingAcceptedResponse;
import com.ticketing.booking.web.dto.BookingResponse;
import com.ticketing.booking.web.dto.CreateBookingRequest;

import com.ticketing.common.error.BusinessRuleException;
import com.ticketing.common.error.ForbiddenException;
import com.ticketing.common.error.NotFoundException;
import com.ticketing.common.event.BookingCreated;
import com.ticketing.common.event.BookingCancelled;
import com.ticketing.common.security.CurrentUser;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class BookingService {

    private final BookingRepository repository;
    private final EventServiceClient eventClient;
    private final BookingEventPublisher publisher;

    public BookingService(
            BookingRepository repository,
            EventServiceClient eventClient,
            BookingEventPublisher publisher) {

        this.repository = repository;
        this.eventClient = eventClient;
        this.publisher = publisher;
    }

    @Transactional
    public BookingAcceptedResponse create(
            CreateBookingRequest request,
            CurrentUser user,
            String token) {

        var availability = eventClient.checkAvailability(
                request.eventId(),
                request.seatIds(),
                token
        );

        if (availability == null
                || !availability.allAvailable()) {

            throw new BusinessRuleException(
                    "Selected seats are not available");
        }

        if (!"PUBLISHED".equals(availability.eventStatus())) {

            throw new BusinessRuleException(
                    "Event is not published");
        }

        if (availability.totalAmount() == null
                || availability.currency() == null) {

            throw new BusinessRuleException(
                    "Invalid seat price");
        }

        Booking booking = new Booking(
                user.id(),
                request.eventId(),
                request.seatIds(),
                availability.totalAmount(),
                availability.currency()
        );

        repository.saveAndFlush(booking);

        publisher.publish(new BookingCreated(
                UUID.randomUUID(),
                Instant.now(),
                booking.getId(),
                booking.getEventId(),
                booking.getUserId(),
                booking.getSeatIds(),
                booking.getTotalAmount(),
                booking.getCurrency(),
                request.paymentToken()
        ));

        return new BookingAcceptedResponse(
                booking.getId(),
                booking.getStatus()
        );
    }

    @Transactional(readOnly = true)
    public BookingResponse getById(
            UUID bookingId,
            CurrentUser user) {

        Booking booking = findBooking(bookingId);

        checkOwnership(booking, user);

        return BookingResponse.from(booking);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getBookings(
            CurrentUser user) {

        List<Booking> bookings = user.admin()
                ? repository.findAll()
                : repository.findByUserIdOrderByCreatedAtDesc(
                user.id());

        return bookings.stream()
                .map(BookingResponse::from)
                .toList();
    }

    @Transactional
    public BookingResponse cancel(
            UUID bookingId,
            CurrentUser user) {

        Booking booking = findBooking(bookingId);

        checkOwnership(booking, user);

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            return BookingResponse.from(booking);
        }

        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BusinessRuleException(
                    "Only confirmed bookings can be cancelled");
        }

        booking.cancel("CUSTOMER_CANCELLED");

        repository.saveAndFlush(booking);

        publisher.publish(new BookingCancelled(
                UUID.randomUUID(),
                Instant.now(),
                booking.getId(),
                booking.getEventId(),
                booking.getSeatIds(),
                "CUSTOMER_CANCELLED"
        ));

        return BookingResponse.from(booking);
    }

    private Booking findBooking(UUID bookingId) {

        return repository.findById(bookingId)
                .orElseThrow(() ->
                        new NotFoundException(
                                "Booking not found"));
    }

    private void checkOwnership(
            Booking booking,
            CurrentUser user) {

        if (!user.admin()
                && !booking.getUserId().equals(user.id())) {

            throw new ForbiddenException(
                    "You cannot access this booking");
        }
    }
}