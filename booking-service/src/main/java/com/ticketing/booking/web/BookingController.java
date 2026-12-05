package com.ticketing.booking.web;

import com.ticketing.booking.application.BookingService;
import com.ticketing.booking.domain.BookingStatus;
import com.ticketing.booking.web.dto.BookingAcceptedResponse;
import com.ticketing.booking.web.dto.BookingResponse;
import com.ticketing.booking.web.dto.BookingItemResponse;
import com.ticketing.booking.web.dto.CreateBookingRequest;
import com.ticketing.common.security.CurrentUser;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.springframework.data.web.PagedModel;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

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
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    @Operation(summary = "Create a new booking")
    public ResponseEntity<BookingAcceptedResponse> create(
            @Valid @RequestBody CreateBookingRequest request,
            JwtAuthenticationToken authentication) {

        var result = service.create(
                request,
                CurrentUser.from(authentication),
                authentication.getToken().getTokenValue()
        );

        return ResponseEntity.accepted().body(result);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    @Operation(summary = "Search own bookings")
    public PagedModel<BookingResponse> getBookings(
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) Long eventId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication authentication) {

        return new PagedModel<>(service.searchBookings(
                CurrentUser.from(authentication),
                status,
                eventId,
                pageRequest(page, size)
        ));
    }

    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Search all bookings as admin")
    public PagedModel<BookingResponse> getAllBookings(
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) Long eventId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication authentication) {

        return new PagedModel<>(service.getAllBookings(
                CurrentUser.from(authentication),
                status,
                eventId,
                pageRequest(page, size)
        ));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    @Operation(summary = "Get booking by ID")
    public BookingResponse getBooking(
            @PathVariable UUID id,
            Authentication authentication) {

        return service.getById(
                id,
                CurrentUser.from(authentication)
        );
    }

    @GetMapping("/{id}/items")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    @Operation(summary = "Get booking items")
    public List<BookingItemResponse> getItems(
            @PathVariable UUID id,
            Authentication authentication) {

        return service.getItems(
                id,
                CurrentUser.from(authentication)
        );
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    @Operation(summary = "Cancel a confirmed booking")
    public BookingResponse cancel(
            @PathVariable UUID id,
            Authentication authentication) {

        return service.cancel(
                id,
                CurrentUser.from(authentication)
        );
    }

    private PageRequest pageRequest(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid pagination parameters"
            );
        }

        return PageRequest.of(
                page,
                size,
                Sort.by(
                    Sort.Order.desc("createdAt"),
                    Sort.Order.desc("id")
                )
        );
    }
}
