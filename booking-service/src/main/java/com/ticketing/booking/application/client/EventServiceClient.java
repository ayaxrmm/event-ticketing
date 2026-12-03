package com.ticketing.booking.application.client;

import com.ticketing.common.error.BusinessRuleException;
import com.ticketing.common.error.NotFoundException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.HttpClientErrorException;

import java.util.List;

@Component
public class EventServiceClient {

    private final RestClient restClient;
    private final CircuitBreaker circuitBreaker;

    public EventServiceClient(
            RestClient eventRestClient,
            CircuitBreakerRegistry registry) {

        this.restClient = eventRestClient;
        this.circuitBreaker =
                registry.circuitBreaker("eventService");
    }

    public SeatAvailabilityResponse checkAvailability(
            Long eventId,
            List<Long> seatIds,
            String token) {

        try {
            return circuitBreaker.executeSupplier(() ->
                    restClient.get()
                            .uri(builder -> builder
                                    .path("/api/v1/events/{eventId}/seats/availability")
                                    .queryParam("seatIds", seatIds)
                                    .build(eventId))
                            .headers(headers ->
                                    headers.setBearerAuth(token))
                            .retrieve()
                            .body(SeatAvailabilityResponse.class)
            );

        } catch (HttpClientErrorException.NotFound ex) {

            throw new NotFoundException("Event not found");

        } catch (HttpClientErrorException.Conflict ex) {

            throw new BusinessRuleException(
                    "Selected seats are unavailable");

        } catch (RuntimeException ex) {

            throw new EventServiceUnavailableException(
                    "Event Service is currently unavailable. "
                            + "Please try again later.", ex);
        }
    }
}