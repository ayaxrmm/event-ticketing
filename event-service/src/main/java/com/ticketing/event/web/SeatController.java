package com.ticketing.event.web;

import com.ticketing.common.security.CurrentUser;
import com.ticketing.event.application.EventApplicationService;
import com.ticketing.event.domain.SeatStatus;
import com.ticketing.event.web.dto.AddSeatsRequest;
import com.ticketing.event.web.dto.SeatAvailabilityResponse;
import com.ticketing.event.web.dto.SeatResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@Validated
@RequestMapping("/api/v1/events/{eventId}/seats")
@Tag(name = "Seats", description = "Seat map of an event")
public class SeatController {
    private final EventApplicationService service;
    private final EventWebMapper mapper;

    public SeatController(EventApplicationService service, EventWebMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @Operation(summary = "Add a block of seats (rows x seatsPerRow) to a DRAFT event")
    @PostMapping
    @PreAuthorize("hasAnyRole('ORGANIZER','ADMIN')")
    public ResponseEntity<List<SeatResponse>> addSeats(@PathVariable Long eventId,
                                                       @Valid @RequestBody AddSeatsRequest request,
                                                       Authentication auth) {
        var created = service.addSeats(eventId, mapper.toCommand(request), CurrentUser.from(auth));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().build().toUri();
        return ResponseEntity.created(location).body(mapper.toSeatResponses(created));
    }

    @Operation(summary = "Seat map, optionally only seats with the given status")
    @GetMapping
    public List<SeatResponse> seats(@PathVariable Long eventId,
                                    @RequestParam(required = false) SeatStatus status) {
        return mapper.toSeatResponses(service.seats(eventId, status));
    }

    @Operation(summary = "Check seats before booking (used by booking-service, sync REST call)")
    @GetMapping("/availability")
    public SeatAvailabilityResponse availability(@PathVariable Long eventId,
                                                 @RequestParam @Size(min = 1, max = 50) List<Long> seatIds) {
        return mapper.toResponse(service.availability(eventId, seatIds));
    }
}
