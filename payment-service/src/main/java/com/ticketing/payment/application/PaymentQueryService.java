package com.ticketing.payment.application;

import com.ticketing.common.error.ForbiddenException;
import com.ticketing.common.error.NotFoundException;
import com.ticketing.common.security.CurrentUser;
import com.ticketing.payment.domain.Payment;
import com.ticketing.payment.persistence.PaymentRepository;
import com.ticketing.payment.persistence.PaymentSearchCriteria;
import com.ticketing.payment.persistence.PaymentSpecifications;
import com.ticketing.payment.persistence.PaymentTotals;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Read-only use cases. Ownership rule: a customer sees only their own payments, an admin sees all.
 */
@Service
@Transactional(readOnly = true)
public class PaymentQueryService {
    private final PaymentRepository payments;

    public PaymentQueryService(PaymentRepository payments) {
        this.payments = payments;
    }

    public Payment get(UUID id, CurrentUser user) {
        Payment payment = payments.findById(id).orElseThrow(() -> NotFoundException.of("Payment", id));
        checkAccess(payment, user);
        return payment;
    }

    public Payment getWithAttempts(UUID id, CurrentUser user) {
        Payment payment = payments.findWithAttemptsById(id).orElseThrow(() -> NotFoundException.of("Payment", id));
        checkAccess(payment, user);
        return payment;
    }

    public Payment getByBooking(UUID bookingId, CurrentUser user) {
        Payment payment = payments.findByBookingId(bookingId)
                .orElseThrow(() -> new NotFoundException("Payment for booking " + bookingId + " not found"));
        checkAccess(payment, user);
        return payment;
    }

    public Page<Payment> search(PaymentSearchCriteria criteria, Pageable pageable, CurrentUser user) {
        PaymentSearchCriteria allowed = user.admin() ? criteria : criteria.withUserId(user.id());
        return payments.findAll(PaymentSpecifications.matching(allowed), pageable);
    }

    public List<PaymentTotals> totals() {
        return payments.totalsByStatus();
    }

    private void checkAccess(Payment payment, CurrentUser user) {
        if (!user.admin() && !payment.isOwnedBy(user.id())) {
            throw new ForbiddenException("You can see only your own payments");
        }
    }
}
