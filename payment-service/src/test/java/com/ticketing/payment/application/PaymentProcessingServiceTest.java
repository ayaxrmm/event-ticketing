package com.ticketing.payment.application;

import com.ticketing.common.error.BusinessRuleException;
import com.ticketing.payment.domain.CardNumber;
import com.ticketing.payment.domain.Payment;
import com.ticketing.payment.domain.PaymentStatus;
import com.ticketing.payment.domain.TestPayments;
import com.ticketing.payment.persistence.PaymentRepository;
import com.ticketing.payment.provider.PaymentProvider;
import com.ticketing.payment.provider.ProviderResponse;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static com.ticketing.payment.domain.TestPayments.CUSTOMER;
import static com.ticketing.payment.domain.TestPayments.DECLINED_CARD;
import static com.ticketing.payment.domain.TestPayments.GOOD_CARD;
import static com.ticketing.payment.domain.TestPayments.NOW;
import static com.ticketing.payment.domain.TestPayments.kzt;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests of the application service. Repository and provider are Mockito mocks,
 * so no database and no Spring context are started.
 */
@ExtendWith(MockitoExtension.class)
class PaymentProcessingServiceTest {
    @Mock
    PaymentRepository payments;
    @Mock
    PaymentProvider provider;

    SimpleMeterRegistry meters = new SimpleMeterRegistry();
    PaymentProcessingService service;

    @BeforeEach
    void setUp() {
        service = new PaymentProcessingService(payments, provider, Clock.fixed(NOW, ZoneOffset.UTC), meters);
    }

    private ChargeCommand command(UUID bookingId, CardNumber card) {
        return new ChargeCommand(bookingId, CUSTOMER, 1L, kzt("100000"), card);
    }

    private double counter(String result) {
        return meters.get("ticketing.payments").tag("result", result).counter().count();
    }

    @Test
    void approvedCardCompletesPaymentAndCountsIt() {
        UUID bookingId = UUID.randomUUID();
        when(payments.findByBookingId(bookingId)).thenReturn(Optional.empty());
        when(provider.name()).thenReturn("STUB");
        when(provider.charge(any(), any())).thenReturn(ProviderResponse.approve());
        when(payments.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        Payment payment = service.charge(command(bookingId, GOOD_CARD));

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.COMPLETED);
        assertThat(payment.getBookingId()).isEqualTo(bookingId);
        assertThat(counter("completed")).isEqualTo(1.0);
        verify(payments).save(payment);
    }

    @Test
    void declinedCardFailsPayment() {
        UUID bookingId = UUID.randomUUID();
        when(payments.findByBookingId(bookingId)).thenReturn(Optional.empty());
        when(provider.name()).thenReturn("STUB");
        when(provider.charge(any(), any())).thenReturn(ProviderResponse.decline("Card declined"));
        when(payments.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        Payment payment = service.charge(command(bookingId, DECLINED_CARD));

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(payment.getFailureReason()).isEqualTo("Card declined");
        assertThat(counter("failed")).isEqualTo(1.0);
    }

    @Test
    void sameBookingIsNeverChargedTwice() {
        Payment existing = TestPayments.completed();
        when(payments.findByBookingId(existing.getBookingId())).thenReturn(Optional.of(existing));

        Payment result = service.charge(command(existing.getBookingId(), GOOD_CARD));

        assertThat(result).isSameAs(existing);
        verify(provider, never()).charge(any(), any());
        verify(payments, never()).save(any());
    }

    @Test
    void cancelledPaidBookingIsRefunded() {
        Payment paid = TestPayments.completed();
        when(payments.findByBookingId(paid.getBookingId())).thenReturn(Optional.of(paid));
        when(provider.name()).thenReturn("STUB");

        service.refundCancelledBooking(paid.getBookingId());

        assertThat(paid.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(counter("refunded")).isEqualTo(1.0);
    }

    @Test
    void cancelledBookingWithFailedPaymentIsIgnored() {
        Payment failed = TestPayments.failed();
        when(payments.findByBookingId(failed.getBookingId())).thenReturn(Optional.of(failed));

        service.refundCancelledBooking(failed.getBookingId());

        assertThat(failed.getStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(counter("refunded")).isZero();
    }

    @Test
    void secondBookingCancelledDoesNotRefundTwice() {
        Payment paid = TestPayments.completed();
        when(payments.findByBookingId(paid.getBookingId())).thenReturn(Optional.of(paid));
        when(provider.name()).thenReturn("STUB");

        service.refundCancelledBooking(paid.getBookingId());
        service.refundCancelledBooking(paid.getBookingId());

        assertThat(paid.getAttempts()).hasSize(2);
        assertThat(counter("refunded")).isEqualTo(1.0);
    }

    @Test
    void adminCannotRefundFailedPayment() {
        Payment failed = TestPayments.failed();
        when(payments.findById(failed.getId())).thenReturn(Optional.of(failed));

        assertThatThrownBy(() -> service.refund(failed.getId()))
                .isInstanceOf(BusinessRuleException.class);
    }
}
