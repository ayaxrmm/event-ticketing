package com.ticketing.payment.persistence;

import com.ticketing.payment.domain.Payment;
import com.ticketing.payment.domain.PaymentStatus;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.UUID;

/**
 * Builds the WHERE part of the search from the criteria.
 * A part that returns null is skipped, so only the filters that were sent are used.
 */
public final class PaymentSpecifications {
    private PaymentSpecifications() {
    }

    public static Specification<Payment> matching(PaymentSearchCriteria c) {
        return Specification.where(statusEquals(c.status()))
                .and(userEquals(c.userId()))
                .and(bookingEquals(c.bookingId()))
                .and(eventEquals(c.eventId()))
                .and(createdFrom(c.from()))
                .and(createdTo(c.to()));
    }

    private static Specification<Payment> statusEquals(PaymentStatus status) {
        return (root, query, cb) -> status == null ? null : cb.equal(root.get("status"), status);
    }

    private static Specification<Payment> userEquals(UUID userId) {
        return (root, query, cb) -> userId == null ? null : cb.equal(root.get("userId"), userId);
    }

    private static Specification<Payment> bookingEquals(UUID bookingId) {
        return (root, query, cb) -> bookingId == null ? null : cb.equal(root.get("bookingId"), bookingId);
    }

    private static Specification<Payment> eventEquals(Long eventId) {
        return (root, query, cb) -> eventId == null ? null : cb.equal(root.get("eventId"), eventId);
    }

    private static Specification<Payment> createdFrom(Instant from) {
        return (root, query, cb) -> from == null ? null : cb.greaterThanOrEqualTo(root.get("createdAt"), from);
    }

    private static Specification<Payment> createdTo(Instant to) {
        return (root, query, cb) -> to == null ? null : cb.lessThanOrEqualTo(root.get("createdAt"), to);
    }
}
