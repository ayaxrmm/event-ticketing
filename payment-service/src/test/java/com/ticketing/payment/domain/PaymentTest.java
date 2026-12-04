package com.ticketing.payment.domain;

import com.ticketing.common.error.BusinessRuleException;
import org.junit.jupiter.api.Test;

import static com.ticketing.payment.domain.TestPayments.CUSTOMER;
import static com.ticketing.payment.domain.TestPayments.NOW;
import static com.ticketing.payment.domain.TestPayments.OTHER_CUSTOMER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Plain JUnit tests of the business rules: no Spring, no database, no mocks.
 */
class PaymentTest {

    @Test
    void newPaymentIsPendingAndKeepsOnlyLast4DigitsOfTheCard() {
        Payment payment = TestPayments.pending();

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(payment.getCardLast4()).isEqualTo("4242");
        assertThat(payment.getAttempts()).isEmpty();
    }

    @Test
    void completeAddsSuccessfulChargeAttempt() {
        Payment payment = TestPayments.pending();

        payment.complete("STUB", "Approved", NOW);

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.COMPLETED);
        assertThat(payment.getAttempts()).singleElement().satisfies(a -> {
            assertThat(a.getNumber()).isEqualTo(1);
            assertThat(a.getType()).isEqualTo(AttemptType.CHARGE);
            assertThat(a.getOutcome()).isEqualTo(AttemptOutcome.SUCCEEDED);
        });
    }

    @Test
    void failKeepsTheReason() {
        Payment payment = TestPayments.pending();

        payment.fail("STUB", "Card declined", NOW);

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(payment.getFailureReason()).isEqualTo("Card declined");
        assertThat(payment.getAttempts().get(0).getOutcome()).isEqualTo(AttemptOutcome.DECLINED);
    }

    @Test
    void completedPaymentCanBeRefunded() {
        Payment payment = TestPayments.completed();

        payment.refund("STUB", NOW);

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(payment.getAttempts()).hasSize(2);
        assertThat(payment.getAttempts().get(1).getType()).isEqualTo(AttemptType.REFUND);
    }

    @Test
    void refundTwiceIsRejected() {
        Payment payment = TestPayments.completed();
        payment.refund("STUB", NOW);

        assertThatThrownBy(() -> payment.refund("STUB", NOW))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("status is REFUNDED");
    }

    @Test
    void failedPaymentCannotBeRefunded() {
        Payment payment = TestPayments.failed();

        assertThatThrownBy(() -> payment.refund("STUB", NOW))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void completedPaymentCannotBeChargedAgain() {
        Payment payment = TestPayments.completed();

        assertThatThrownBy(() -> payment.complete("STUB", "Approved", NOW))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void ownershipIsCheckedByUserId() {
        Payment payment = TestPayments.pending();

        assertThat(payment.isOwnedBy(CUSTOMER)).isTrue();
        assertThat(payment.isOwnedBy(OTHER_CUSTOMER)).isFalse();
    }
}
