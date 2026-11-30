package com.ticketing.event.application;

import com.ticketing.common.error.NotFoundException;
import com.ticketing.event.config.EventServiceProperties;
import com.ticketing.event.domain.Event;
import com.ticketing.event.domain.Money;
import com.ticketing.event.persistence.EventRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

@Service
public class SeatReservationService {
    private static final Logger log = LoggerFactory.getLogger(SeatReservationService.class);

    private final EventRepository events;
    private final EventServiceProperties properties;
    private final Clock clock;
    private final Counter seatsHeld;
    private final Counter seatsSold;
    private final Counter seatsReleased;

    public SeatReservationService(EventRepository events, EventServiceProperties properties,
                                  Clock clock, MeterRegistry meterRegistry) {
        this.events = events;
        this.properties = properties;
        this.clock = clock;

        this.seatsHeld = Counter.builder("ticketing.seats.held").description("Seats held for bookings").register(meterRegistry);
        this.seatsSold = Counter.builder("ticketing.seats.sold").description("Seats sold").register(meterRegistry);
        this.seatsReleased = Counter.builder("ticketing.seats.released").description("Seats released by compensation").register(meterRegistry);
    }

    @Transactional
    public Money hold(UUID bookingId, Long eventId, List<Long> seatIds) {
        Event event = load(eventId);
        Money total = event.holdSeats(bookingId, seatIds, properties.maxSeatsPerBooking(), clock.instant());
        seatsHeld.increment(seatIds.size());
        log.info("Held {} seats of event {} for booking {}", seatIds.size(), eventId, bookingId);
        return total;
    }

    @Transactional
    public void sell(UUID bookingId, Long eventId, List<Long> seatIds) {
        load(eventId).sellSeats(bookingId, seatIds);
        seatsSold.increment(seatIds.size());
        log.info("Sold {} seats of event {} for booking {}", seatIds.size(), eventId, bookingId);
    }

    @Transactional
    public void release(UUID bookingId, Long eventId, List<Long> seatIds) {
        int released = load(eventId).releaseSeats(bookingId, seatIds);
        seatsReleased.increment(released);
        log.info("Released {} seats of event {} for cancelled booking {}", released, eventId, bookingId);
    }

    private Event load(Long eventId) {
        return events.findWithSeatsById(eventId).orElseThrow(() -> NotFoundException.of("Event", eventId));
    }
}
