package com.ticketing.payment.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CardNumberTest {

    @Test
    void toStringNeverShowsTheFullNumber() {
        CardNumber card = new CardNumber("4242424242424242");

        assertThat(card.last4()).isEqualTo("4242");
        assertThat(card.toString()).isEqualTo("**** 4242").doesNotContain("424242424242");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "4242", "4242-4242-4242-4242", "abcdabcdabcdabcd"})
    void invalidNumbersAreRejected(String value) {
        assertThatThrownBy(() -> new CardNumber(value))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
