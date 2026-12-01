package com.ticketing.payment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * One call to the payment provider: a charge or a refund, and how it ended.
 * Created only by Payment (the aggregate root), so the constructor is package-private.
 */
@Entity
@Table(name = "payment_attempts")
public class PaymentAttempt {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_id")
    private Payment payment;

    @Column(name = "attempt_number", nullable = false)
    private int number;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AttemptType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AttemptOutcome outcome;

    @Column(nullable = false, length = 30)
    private String provider;

    @Column(length = 200)
    private String message;

    @Column(name = "attempted_at", nullable = false)
    private Instant attemptedAt;

    protected PaymentAttempt() {
    }

    PaymentAttempt(Payment payment, int number, AttemptType type, AttemptOutcome outcome,
                   String provider, String message, Instant attemptedAt) {
        this.payment = payment;
        this.number = number;
        this.type = type;
        this.outcome = outcome;
        this.provider = provider;
        this.message = message;
        this.attemptedAt = attemptedAt;
    }

    public Long getId() {
        return id;
    }

    public int getNumber() {
        return number;
    }

    public AttemptType getType() {
        return type;
    }

    public AttemptOutcome getOutcome() {
        return outcome;
    }

    public String getProvider() {
        return provider;
    }

    public String getMessage() {
        return message;
    }

    public Instant getAttemptedAt() {
        return attemptedAt;
    }
}
