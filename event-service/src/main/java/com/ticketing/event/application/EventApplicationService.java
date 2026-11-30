package com.ticketing.event.application;

import com.ticketing.common.error.ForbiddenException;
import com.ticketing.common.error.NotFoundException;
import com.ticketing.common.security.CurrentUser;
import com.ticketing.event.config.EventServiceProperties;
import com.ticketing.event.domain.Event;
import com.ticketing.event.domain.EventStatus;
import com.ticketing.event.domain.Money;
import com.ticketing.event.domain.Seat;
import com.ticketing.event.domain.SeatStatus;
import com.ticketing.event.domain.TimeRange;
import com.ticketing.event.persistence.EventRepository;
import com.ticketing.event.persistence.EventSearchCriteria;
import com.ticketing.event.persistence.EventSpecifications;
import com.ticketing.event.persistence.SeatRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class EventApplicationService {
    private final EventRepository events;
    private final SeatRepository seats;
    private final EventServiceProperties properties;
    private final Clock clock;
    private final Counter eventsPublished;

    public EventApplicationService(EventRepository events, SeatRepository seats,
                                   EventServiceProperties properties, Clock clock, MeterRegistry meterRegistry) {
        this.events = events;
        this.seats = seats;
        this.properties = properties;
        this.clock = clock;
        this.eventsPublished = Counter.builder("ticketing.events.published")
                .description("Number of events published by organizers")
                .register(meterRegistry);
    }

    @Transactional
    public Event create(CreateEventCommand cmd, CurrentUser user) {
        Event event = new Event(user.id(), cmd.title(), cmd.description(), cmd.category(),
                cmd.venue(), cmd.city(), TimeRange.of(cmd.startsAt(), cmd.endsAt()), now());
        return events.save(event);
    }

    @Transactional
    public Event update(Long id, CreateEventCommand cmd, CurrentUser user) {
        Event event = loadOwned(id, user);
        event.updateDetails(cmd.title(), cmd.description(), cmd.category(), cmd.venue(), cmd.city(),
                TimeRange.of(cmd.startsAt(), cmd.endsAt()), now());
        return event;
    }

    @Transactional
    public Event publish(Long id, CurrentUser user) {
        Event event = loadOwnedWithSeats(id, user);
        event.publish(now());
        eventsPublished.increment();
        return event;
    }

    @Transactional
    public void cancel(Long id, CurrentUser user) {
        Event event = loadOwnedWithSeats(id, user);
        event.cancel(now());
    }

    @Transactional
    public List<Seat> addSeats(Long eventId, AddSeatsCommand cmd, CurrentUser user) {
        Event event = loadOwnedWithSeats(eventId, user);
        String currency = cmd.currency() == null ? properties.defaultCurrency() : cmd.currency();
        List<Seat> created = event.addSeatBlock(cmd.section(), cmd.rows(), cmd.seatsPerRow(),
                Money.of(cmd.price(), currency), properties.maxSeatsPerEvent());
        events.saveAndFlush(event);
        return created;
    }

    @Transactional(readOnly = true)
    public EventSummary get(Long id) {
        Event event = events.findById(id).orElseThrow(() -> NotFoundException.of("Event", id));
        return new EventSummary(event, seats.countByEventIdAndStatus(id, SeatStatus.AVAILABLE));
    }

    @Transactional(readOnly = true)
    public Page<EventSummary> search(EventSearchCriteria criteria, Pageable pageable) {
        Page<Event> page = events.findAll(EventSpecifications.matching(criteria), pageable);
        return withAvailability(page);
    }

    @Transactional(readOnly = true)
    public Page<EventSummary> myEvents(CurrentUser user, Pageable pageable) {
        return withAvailability(events.findByOrganizerId(user.id(), pageable));
    }

    @Transactional(readOnly = true)
    public List<Seat> seats(Long eventId, SeatStatus status) {
        ensureExists(eventId);
        return status == null ? seats.findByEvent(eventId) : seats.findByEventAndStatus(eventId, status);
    }

    @Transactional(readOnly = true)
    public SeatAvailability availability(Long eventId, Collection<Long> seatIds) {
        Event event = events.findById(eventId).orElseThrow(() -> NotFoundException.of("Event", eventId));
        List<Seat> found = seats.findByEventAndIds(eventId, seatIds);
        if (found.size() != seatIds.size()) {
            throw new NotFoundException("Some seats do not belong to event " + eventId);
        }
        boolean allAvailable = event.getStatus() == EventStatus.PUBLISHED
                && !event.getSchedule().hasStartedAt(now())
                && found.stream().allMatch(Seat::isAvailable);
        return new SeatAvailability(eventId, event.getStatus(), found, allAvailable);
    }

    private Page<EventSummary> withAvailability(Page<Event> page) {
        List<Long> ids = page.getContent().stream().map(Event::getId).toList();
        Map<Long, Long> available = ids.isEmpty() ? Map.of()
                : seats.countAvailableByEventIds(ids).stream()
                .collect(Collectors.toMap(SeatRepository.AvailableSeatsView::getEventId,
                        SeatRepository.AvailableSeatsView::getAvailable));
        return page.map(e -> new EventSummary(e, available.getOrDefault(e.getId(), 0L)));
    }

    private Event loadOwned(Long id, CurrentUser user) {
        Event event = events.findById(id).orElseThrow(() -> NotFoundException.of("Event", id));
        checkOwner(event, user);
        return event;
    }

    private Event loadOwnedWithSeats(Long id, CurrentUser user) {
        Event event = events.findWithSeatsById(id).orElseThrow(() -> NotFoundException.of("Event", id));
        checkOwner(event, user);
        return event;
    }

    private void checkOwner(Event event, CurrentUser user) {
        if (!user.admin() && !event.isOwnedBy(user.id())) {
            throw new ForbiddenException("You are not the organizer of event " + event.getId());
        }
    }

    private void ensureExists(Long eventId) {
        if (!events.existsById(eventId)) {
            throw NotFoundException.of("Event", eventId);
        }
    }

    private Instant now() {
        return clock.instant();
    }
}
