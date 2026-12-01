package com.ticketing.event.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

public final class TestData {
    public static final Instant NOW = Instant.parse("2027-01-01T10:00:00Z");
    public static final UUID ORGANIZER = UUID.fromString("22222222-2222-2222-2222-222222222222");
    public static final UUID OTHER_USER = UUID.fromString("33333333-3333-3333-3333-333333333333");

    private TestData() {
    }

    public static Event draftEvent() {
        Event event = new Event(ORGANIZER, "Concert", "desc", EventCategory.CONCERT, "Arena", "Almaty",
                TimeRange.of(NOW.plus(30, ChronoUnit.DAYS), NOW.plus(30, ChronoUnit.DAYS).plus(3, ChronoUnit.HOURS)),
                NOW);
        event.assignIdForTest(1L);
        return event;
    }

    public static Event draftEventWithSeats() {
        Event event = draftEvent();
        List<Seat> seats = event.addSeatBlock("A", 1, 3, Money.of(new BigDecimal("100"), "KZT"), 100);
        for (int i = 0; i < seats.size(); i++) {
            seats.get(i).assignIdForTest(i + 1L);
        }
        return event;
    }

    public static Event publishedEventWithSeats() {
        Event event = draftEventWithSeats();
        event.publish(NOW);
        return event;
    }

    public static Event withId(Event event, Long id) {
        event.assignIdForTest(id);
        return event;
    }
}
