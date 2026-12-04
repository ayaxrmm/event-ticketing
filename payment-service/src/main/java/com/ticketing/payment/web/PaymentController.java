package com.ticketing.payment.web;

import com.ticketing.common.security.CurrentUser;
import com.ticketing.payment.application.PaymentProcessingService;
import com.ticketing.payment.application.PaymentQueryService;
import com.ticketing.payment.domain.PaymentStatus;
import com.ticketing.payment.persistence.PaymentSearchCriteria;
import com.ticketing.payment.web.dto.PageResponse;
import com.ticketing.payment.web.dto.PaymentAttemptResponse;
import com.ticketing.payment.web.dto.PaymentResponse;
import com.ticketing.payment.web.dto.PaymentTotalsResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Payments are created by Kafka (SeatsHeld), so the API only reads them and lets an admin refund.
 * Every endpoint needs a valid JWT (see SecurityConfig).
 */
@RestController
@RequestMapping("/api/v1/payments")
@Tag(name = "Payments", description = "Payments of bookings (simulated)")
public class PaymentController {
    private final PaymentQueryService queries;
    private final PaymentProcessingService processing;
    private final PaymentWebMapper mapper;

    public PaymentController(PaymentQueryService queries, PaymentProcessingService processing,
                             PaymentWebMapper mapper) {
        this.queries = queries;
        this.processing = processing;
        this.mapper = mapper;
    }

    @Operation(summary = "Search payments (paged and filtered). A customer sees only their own payments")
    @GetMapping
    public PageResponse<PaymentResponse> search(
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false) UUID userId,
            @RequestParam(required = false) UUID bookingId,
            @RequestParam(required = false) Long eventId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            Authentication auth) {
        var criteria = new PaymentSearchCriteria(status, userId, bookingId, eventId, from, to);
        return PageResponse.of(queries.search(criteria, pageable, CurrentUser.from(auth)).map(mapper::toResponse));
    }

    @Operation(summary = "Get one payment (owner or ADMIN)")
    @GetMapping("/{id}")
    public PaymentResponse get(@PathVariable UUID id, Authentication auth) {
        return mapper.toResponse(queries.get(id, CurrentUser.from(auth)));
    }

    @Operation(summary = "Get the payment of a booking (owner or ADMIN)")
    @GetMapping("/by-booking/{bookingId}")
    public PaymentResponse getByBooking(@PathVariable UUID bookingId, Authentication auth) {
        return mapper.toResponse(queries.getByBooking(bookingId, CurrentUser.from(auth)));
    }

    @Operation(summary = "History of charges and refunds of one payment (owner or ADMIN)")
    @GetMapping("/{id}/attempts")
    public List<PaymentAttemptResponse> attempts(@PathVariable UUID id, Authentication auth) {
        return mapper.toAttemptResponses(queries.getWithAttempts(id, CurrentUser.from(auth)).getAttempts());
    }

    @Operation(summary = "Refund a completed payment (ADMIN)")
    @PostMapping("/{id}/refund")
    @PreAuthorize("hasRole('ADMIN')")
    public PaymentResponse refund(@PathVariable UUID id) {
        return mapper.toResponse(processing.refund(id));
    }

    @Operation(summary = "Number and sum of payments per status (ADMIN)")
    @GetMapping("/totals")
    @PreAuthorize("hasRole('ADMIN')")
    public List<PaymentTotalsResponse> totals() {
        return queries.totals().stream().map(mapper::toResponse).toList();
    }
}
