package com.ticketing.event.persistence;

import com.ticketing.event.domain.Event;
import com.ticketing.event.domain.EventCategory;
import com.ticketing.event.domain.EventStatus;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;

public final class EventSpecifications {
    private EventSpecifications() {
    }

    public static Specification<Event> matching(EventSearchCriteria c) {
        return Specification.where(titleContains(c.q()))
                .and(cityEquals(c.city()))
                .and(categoryEquals(c.category()))
                .and(statusEquals(c.status()))
                .and(startsAfter(c.from()))
                .and(startsBefore(c.to()));
    }

    private static Specification<Event> titleContains(String q) {
        return (root, query, cb) -> q == null || q.isBlank() ? null
                : cb.like(cb.lower(root.get("title")), "%" + q.toLowerCase() + "%");
    }

    private static Specification<Event> cityEquals(String city) {
        return (root, query, cb) -> city == null || city.isBlank() ? null
                : cb.equal(cb.lower(root.get("city")), city.toLowerCase());
    }

    private static Specification<Event> categoryEquals(EventCategory category) {
        return (root, query, cb) -> category == null ? null : cb.equal(root.get("category"), category);
    }

    private static Specification<Event> statusEquals(EventStatus status) {
        return (root, query, cb) -> status == null ? null : cb.equal(root.get("status"), status);
    }

    private static Specification<Event> startsAfter(Instant from) {
        return (root, query, cb) -> from == null ? null
                : cb.greaterThanOrEqualTo(root.get("schedule").get("startsAt"), from);
    }

    private static Specification<Event> startsBefore(Instant to) {
        return (root, query, cb) -> to == null ? null
                : cb.lessThanOrEqualTo(root.get("schedule").get("startsAt"), to);
    }
}
