package com.ticketing.booking.web;

import com.ticketing.booking.application.BookingService;
import com.ticketing.booking.web.dto.BookingAcceptedResponse;
import com.ticketing.booking.web.dto.BookingResponse;
import com.ticketing.booking.web.dto.CreateBookingRequest;

import com.ticketing.common.security.CurrentUser;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/bookings")
@Tag(name = "Bookings")
public class BookingController {

    private final BookingService service;

    public BookingController(BookingService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Create a new booking")
    public ResponseEntity<BookingAcceptedResponse> create(
            @Valid @RequestBody CreateBookingRequest request,
            JwtAuthenticationToken authentication) {

        boolean allowed = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority()
                                .equals("ROLE_CUSTOMER")
                                || authority.getAuthority()
                                .equals("ROLE_ADMIN"));

        if (!allowed) {
            throw new AccessDeniedException(
                    "Only customers and admins can book seats");
        }

        var result = service.create(
                request,
                CurrentUser.from(authentication),
                authentication.getToken().getTokenValue()
        );

        return ResponseEntity.accepted().body(result);
    }

    @GetMapping
    @Operation(summary = "Get bookings")
    public List<BookingResponse> getBookings(
            Authentication authentication) {

        return service.getBookings(
                CurrentUser.from(authentication));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get booking by ID")
    public BookingResponse getBooking(
            @PathVariable UUID id,
            Authentication authentication) {

        return service.getById(
                id,
                CurrentUser.from(authentication));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel a confirmed booking")
    public BookingResponse cancel(
            @PathVariable UUID id,
            Authentication authentication) {

        return service.cancel(
                id,
                CurrentUser.from(authentication));
    }
}