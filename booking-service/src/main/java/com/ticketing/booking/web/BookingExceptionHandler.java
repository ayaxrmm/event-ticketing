package com.ticketing.booking.web;

import com.ticketing.booking.application.client.EventServiceUnavailableException;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.time.Instant;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class BookingExceptionHandler {

    @ExceptionHandler(EventServiceUnavailableException.class)
    public ProblemDetail handleEventServiceUnavailable(
            EventServiceUnavailableException ex) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.SERVICE_UNAVAILABLE,
                ex.getMessage()
        );

        problem.setType(URI.create("about:blank"));
        problem.setProperty("timestamp", Instant.now());

        String correlationId = MDC.get("correlationId");

        if (correlationId != null) {
            problem.setProperty("correlationId", correlationId);
        }

        return problem;
    }
}