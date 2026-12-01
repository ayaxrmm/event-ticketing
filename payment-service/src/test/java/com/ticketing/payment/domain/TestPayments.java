package com.ticketing.payment.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Ready-made objects for tests, so each test shows only what matters to it.
 */
public final class TestPayments {
    public static final UUID CUSTOMER = UUID.fromString("33333333-3333-3333-3333-333333333333");
    public static final UUID OTHER_CUSTOMER = UUID.fromString("44444444-4444-4444-4444-444444444444");
    public static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");
    public static final CardNumber GOOD_CARD = new CardNumber("4242424242424242");
    public static final CardNumber DECLINED_CARD = new CardNumber("4000000000000002");

    private TestPayments() {
    }

    public static Money kzt(String amount) {
        return Money.of(new BigDecimal(amount), "KZT");
    }

    public static Payment pending() {
        return Payment.start(UUID.randomUUID(), CUSTOMER, 1L, kzt("100000"), GOOD_CARD, NOW);
    }

    public static Payment completed() {
        Payment payment = pending();
        payment.complete("STUB", "Approved", NOW);
        return payment;
    }

    public static Payment failed() {
        Payment payment = pending();
        payment.fail("STUB", "Card declined", NOW);
        return payment;
    }
}
