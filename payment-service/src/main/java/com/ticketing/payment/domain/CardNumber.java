package com.ticketing.payment.domain;

/**
 * Value object: a card number that arrives as the payment token.
 * The full number lives only in memory while the payment is processed.
 * It is never saved and never logged: toString() shows only the last 4 digits.
 */
public record CardNumber(String value) {

    public CardNumber {
        if (value == null || !value.matches("\\d{12,19}")) {
            throw new IllegalArgumentException("Card number must contain 12 to 19 digits");
        }
    }

    public String last4() {
        return value.substring(value.length() - 4);
    }

    @Override
    public String toString() {
        return "**** " + last4();
    }
}
