package com.ticketing.payment.application;

import com.ticketing.common.error.ForbiddenException;
import com.ticketing.common.error.NotFoundException;
import com.ticketing.common.security.CurrentUser;
import com.ticketing.payment.domain.Payment;
import com.ticketing.payment.domain.TestPayments;
import com.ticketing.payment.persistence.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static com.ticketing.payment.domain.TestPayments.CUSTOMER;
import static com.ticketing.payment.domain.TestPayments.OTHER_CUSTOMER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/**
 * Ownership rule: a customer sees only their own payment, an admin sees every payment.
 */
@ExtendWith(MockitoExtension.class)
class PaymentQueryServiceTest {
    @Mock
    PaymentRepository payments;
    @InjectMocks
    PaymentQueryService service;

    @Test
    void ownerSeesTheirPayment() {
        Payment payment = TestPayments.completed();
        when(payments.findById(payment.getId())).thenReturn(Optional.of(payment));

        assertThat(service.get(payment.getId(), new CurrentUser(CUSTOMER, false))).isSameAs(payment);
    }

    @Test
    void otherCustomerGetsForbidden() {
        Payment payment = TestPayments.completed();
        when(payments.findById(payment.getId())).thenReturn(Optional.of(payment));

        assertThatThrownBy(() -> service.get(payment.getId(), new CurrentUser(OTHER_CUSTOMER, false)))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void adminSeesAnyPayment() {
        Payment payment = TestPayments.completed();
        when(payments.findById(payment.getId())).thenReturn(Optional.of(payment));

        assertThat(service.get(payment.getId(), new CurrentUser(OTHER_CUSTOMER, true))).isSameAs(payment);
    }

    @Test
    void unknownPaymentIsNotFound() {
        UUID id = UUID.randomUUID();
        when(payments.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(id, new CurrentUser(CUSTOMER, false)))
                .isInstanceOf(NotFoundException.class);
    }
}
