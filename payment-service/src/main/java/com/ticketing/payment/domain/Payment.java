package com.ticketing.payment.domain;

import com.ticketing.common.error.BusinessRuleException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Aggregate root: the payment of one booking together with its attempts.
 *
 * Business rules (invariants) live here, not in services:
 *  - a new payment starts as PENDING;
 *  - only a PENDING payment can be completed or failed;
 *  - only a COMPLETED payment can be refunded, and only once.
 */
@Entity
@Table(name = "payments")
public class Payment {
    @Id
    private UUID id;

    @Column(name = "booking_id", nullable = false, unique = true)
    private UUID bookingId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "event_id", nullable = false)
    private Long eventId;

    @Embedded
    private Money amount;

    @Column(name = "card_last4", nullable = false, length = 4)
    private String cardLast4;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status;

    @Column(name = "failure_reason", length = 200)
    private String failureReason;

    @OneToMany(mappedBy = "payment", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("number ASC")
    private List<PaymentAttempt> attempts = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;

    protected Payment() {
    }

    private Payment(UUID bookingId, UUID userId, Long eventId, Money amount, String cardLast4, Instant now) {
        this.id = UUID.randomUUID();
        this.bookingId = bookingId;
        this.userId = userId;
        this.eventId = eventId;
        this.amount = amount;
        this.cardLast4 = cardLast4;
        this.status = PaymentStatus.PENDING;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public static Payment start(UUID bookingId, UUID userId, Long eventId, Money amount,
                                CardNumber card, Instant now) {
        if (bookingId == null || userId == null || eventId == null) {
            throw new IllegalArgumentException("Booking, user and event are required");
        }
        return new Payment(bookingId, userId, eventId, amount, card.last4(), now);
    }

    public void complete(String provider, String message, Instant now) {
        ensureStatus(PaymentStatus.PENDING, "complete");
        addAttempt(AttemptType.CHARGE, AttemptOutcome.SUCCEEDED, provider, message, now);
        this.status = PaymentStatus.COMPLETED;
        this.updatedAt = now;
    }

    public void fail(String provider, String reason, Instant now) {
        ensureStatus(PaymentStatus.PENDING, "fail");
        addAttempt(AttemptType.CHARGE, AttemptOutcome.DECLINED, provider, reason, now);
        this.status = PaymentStatus.FAILED;
        this.failureReason = reason;
        this.updatedAt = now;
    }

    public void refund(String provider, Instant now) {
        ensureStatus(PaymentStatus.COMPLETED, "refund");
        addAttempt(AttemptType.REFUND, AttemptOutcome.SUCCEEDED, provider, "Refunded", now);
        this.status = PaymentStatus.REFUNDED;
        this.updatedAt = now;
    }

    public boolean isOwnedBy(UUID userId) {
        return this.userId.equals(userId);
    }

    private void ensureStatus(PaymentStatus expected, String action) {
        if (status != expected) {
            throw new BusinessRuleException(
                    "Cannot " + action + " payment " + id + ": status is " + status + ", expected " + expected);
        }
    }

    private void addAttempt(AttemptType type, AttemptOutcome outcome, String provider, String message, Instant now) {
        attempts.add(new PaymentAttempt(this, attempts.size() + 1, type, outcome, provider, message, now));
    }

    public UUID getId() {
        return id;
    }

    public UUID getBookingId() {
        return bookingId;
    }

    public UUID getUserId() {
        return userId;
    }

    public Long getEventId() {
        return eventId;
    }

    public Money getAmount() {
        return amount;
    }

    public String getCardLast4() {
        return cardLast4;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public List<PaymentAttempt> getAttempts() {
        return Collections.unmodifiableList(attempts);
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
