package com.ticketing.booking.application.client;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
public class EventServiceUnavailableException
        extends RuntimeException {

    public EventServiceUnavailableException(String message) {
        super(message);
    }

    public EventServiceUnavailableException(
            String message, Throwable cause) {
        super(message, cause);
    }
}