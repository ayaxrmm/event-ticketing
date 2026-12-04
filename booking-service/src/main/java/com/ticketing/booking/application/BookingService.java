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
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import com.ticketing.booking.web.dto.BookingItemResponse;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.math.BigDecimal;
import java.util.UUID;

@Service
public class BookingService {

    private final BookingRepository repository;
    private final EventServiceClient eventClient;
    private final BookingEventPublisher publisher;
    private final Counter bookingsCreated;

    public BookingService(
            BookingRepository repository,
            EventServiceClient eventClient,
            BookingEventPublisher publisher,
            MeterRegistry meterRegistry) {

        this.repository = repository;
        this.eventClient = eventClient;
        this.publisher = publisher;
        this.bookingsCreated = Counter.builder("ticketing.bookings.created")
                .description("Total number of successfully created bookings")
                .register(meterRegistry);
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

        Map<Long, BigDecimal> seatPrices = new LinkedHashMap<>();

        if (availability.seats() == null) {
            throw new BusinessRuleException("Seat prices are missing");
        }

        for (Long seatId : request.seatIds()) {
            var seat = availability.seats().stream()
                    .filter(item -> seatId.equals(item.id()))
                    .findFirst()
                    .orElseThrow(() ->
                            new BusinessRuleException("Seat not found"));

            if (seat.price() == null || seat.price().signum() < 0) {
                throw new BusinessRuleException("Invalid seat price");
            }

            seatPrices.put(seatId, seat.price());
        }

        BigDecimal calculatedTotal = seatPrices.values().stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (calculatedTotal.compareTo(availability.totalAmount()) != 0) {
            throw new BusinessRuleException("Seat price total mismatch");
        }

        Booking booking = new Booking(
                user.id(),
                request.eventId(),
                seatPrices,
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

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            bookingsCreated.increment();
                        }
                    }
            );
        } else {
            bookingsCreated.increment();
        }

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

    @Transactional(readOnly = true)
    public Page<BookingResponse> searchBookings(
            CurrentUser user,
            BookingStatus status,
            Long eventId,
            Pageable pageable) {

        return search(
                user.id(), status, eventId, pageable
        );
    }

    @Transactional(readOnly = true)
    public Page<BookingResponse> getAllBookings(
            CurrentUser user,
            BookingStatus status,
            Long eventId,
            Pageable pageable) {

        if (!user.admin()) {
            throw new ForbiddenException("Admin access required");
        }

        return search(null, status, eventId, pageable);
    }

    private Page<BookingResponse> search(
            UUID userId,
            BookingStatus status,
            Long eventId,
            Pageable pageable) {

        Specification<Booking> spec =
                (root, query, cb) -> cb.conjunction();

        if (userId != null) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("userId"), userId));
        }

        if (status != null) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("status"), status));
        }

        if (eventId != null) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("eventId"), eventId));
        }

        return repository.findAll(spec, pageable)
                .map(BookingResponse::from);
    }

    @Transactional(readOnly = true)
    public List<BookingItemResponse> getItems(
            UUID bookingId,
            CurrentUser user) {

        Booking booking = findBooking(bookingId);
        checkOwnership(booking, user);

        return booking.getItems().stream()
                .map(BookingItemResponse::from)
                .toList();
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