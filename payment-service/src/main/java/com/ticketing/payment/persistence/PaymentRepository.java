package com.ticketing.payment.persistence;

import com.ticketing.payment.domain.Payment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * One repository per aggregate root: attempts are always loaded and saved through Payment.
 */
public interface PaymentRepository extends JpaRepository<Payment, UUID>, JpaSpecificationExecutor<Payment> {

    Optional<Payment> findByBookingId(UUID bookingId);

    /** Loads the payment and its attempts in one query (no N+1). */
    @EntityGraph(attributePaths = "attempts")
    Optional<Payment> findWithAttemptsById(UUID id);

    @Query("""
            select new com.ticketing.payment.persistence.PaymentTotals(
                   p.status, p.amount.currency, count(p), sum(p.amount.amount))
            from Payment p
            group by p.status, p.amount.currency
            order by p.status, p.amount.currency""")
    List<PaymentTotals> totalsByStatus();
}
