package com.ticketing.payment.web;

import com.ticketing.payment.domain.Payment;
import com.ticketing.payment.domain.PaymentAttempt;
import com.ticketing.payment.persistence.PaymentTotals;
import com.ticketing.payment.web.dto.PaymentAttemptResponse;
import com.ticketing.payment.web.dto.PaymentResponse;
import com.ticketing.payment.web.dto.PaymentTotalsResponse;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Converts domain objects into API DTOs. All mapping is in one place, not spread over the controller.
 */
@Component
public class PaymentWebMapper {

    public PaymentResponse toResponse(Payment p) {
        return new PaymentResponse(p.getId(), p.getBookingId(), p.getUserId(), p.getEventId(),
                p.getAmount().amount(), p.getAmount().currency(), p.getCardLast4(),
                p.getStatus(), p.getFailureReason(), p.getCreatedAt(), p.getUpdatedAt());
    }

    public PaymentAttemptResponse toResponse(PaymentAttempt a) {
        return new PaymentAttemptResponse(a.getNumber(), a.getType(), a.getOutcome(),
                a.getProvider(), a.getMessage(), a.getAttemptedAt());
    }

    public List<PaymentAttemptResponse> toAttemptResponses(List<PaymentAttempt> attempts) {
        return attempts.stream().map(this::toResponse).toList();
    }

    public PaymentTotalsResponse toResponse(PaymentTotals t) {
        return new PaymentTotalsResponse(t.status(), t.currency(), t.count(), t.totalAmount());
    }
}
