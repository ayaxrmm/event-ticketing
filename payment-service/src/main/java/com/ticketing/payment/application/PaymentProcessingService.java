package com.ticketing.payment.application;

import com.ticketing.common.error.NotFoundException;
import com.ticketing.payment.domain.Payment;
import com.ticketing.payment.domain.PaymentStatus;
import com.ticketing.payment.persistence.PaymentRepository;
import com.ticketing.payment.provider.PaymentProvider;
import com.ticketing.payment.provider.ProviderResponse;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;

/**
 * Use cases that change payments: charge a booking, refund a cancelled booking, refund by an admin.
 * Each public method is one transaction.
 */
@Service
public class PaymentProcessingService {
    private static final Logger log = LoggerFactory.getLogger(PaymentProcessingService.class);

    private final PaymentRepository payments;
    private final PaymentProvider provider;
    private final Clock clock;
    private final Counter completed;
    private final Counter failed;
    private final Counter refunded;

    public PaymentProcessingService(PaymentRepository payments, PaymentProvider provider,
                                    Clock clock, MeterRegistry meterRegistry) {
        this.payments = payments;
        this.provider = provider;
        this.clock = clock;
        this.completed = Counter.builder("ticketing.payments")
                .tag("result", "completed").description("Payments charged successfully")
                .register(meterRegistry);
        this.failed = Counter.builder("ticketing.payments")
                .tag("result", "failed").description("Payments declined by the provider")
                .register(meterRegistry);
        this.refunded = Counter.builder("ticketing.payments")
                .tag("result", "refunded").description("Payments refunded")
                .register(meterRegistry);
    }

    /**
     * Charges a booking exactly once. If Kafka delivers the same SeatsHeld twice,
     * the second call finds the existing payment and returns it without charging again (idempotency).
     */
    @Transactional
    public Payment charge(ChargeCommand command) {
        Optional<Payment> existing = payments.findByBookingId(command.bookingId());
        if (existing.isPresent()) {
            log.info("Booking {} is already paid (payment {}), not charging again",
                    command.bookingId(), existing.get().getId());
            return existing.get();
        }

        Payment payment = Payment.start(command.bookingId(), command.userId(), command.eventId(),
                command.amount(), command.card(), clock.instant());
        ProviderResponse response = provider.charge(command.card(), command.amount());

        if (response.approved()) {
            payment.complete(provider.name(), response.message(), clock.instant());
            completed.increment();
        } else {
            payment.fail(provider.name(), response.message(), clock.instant());
            failed.increment();
        }
        log.info("Payment {} for booking {} is {} (card {})",
                payment.getId(), payment.getBookingId(), payment.getStatus(), command.card());
        return payments.save(payment);
    }

    /**
     * Compensation for a cancelled booking: a paid booking gets its money back, anything else is ignored.
     * Calling it twice is safe: after the first refund the status is REFUNDED, so the second call does nothing.
     */
    @Transactional
    public void refundCancelledBooking(UUID bookingId) {
        Optional<Payment> found = payments.findByBookingId(bookingId);
        if (found.isEmpty() || found.get().getStatus() != PaymentStatus.COMPLETED) {
            log.info("Booking {} cancelled: nothing to refund", bookingId);
            return;
        }
        Payment payment = found.get();
        payment.refund(provider.name(), clock.instant());
        refunded.increment();
        log.info("Payment {} refunded because booking {} was cancelled", payment.getId(), bookingId);
    }

    /**
     * Manual refund by an admin. Unlike the Kafka path, a wrong status is an error (409 Conflict).
     */
    @Transactional
    public Payment refund(UUID paymentId) {
        Payment payment = payments.findById(paymentId)
                .orElseThrow(() -> NotFoundException.of("Payment", paymentId));
        payment.refund(provider.name(), clock.instant());
        refunded.increment();
        log.info("Payment {} refunded by an admin", paymentId);
        return payment;
    }
}
