package com.ticketing.event.web;

import com.ticketing.common.security.CurrentUser;
import com.ticketing.event.application.EventApplicationService;
import com.ticketing.event.domain.Event;
import com.ticketing.event.domain.EventCategory;
import com.ticketing.event.domain.EventStatus;
import com.ticketing.event.persistence.EventSearchCriteria;
import com.ticketing.event.web.dto.EventRequest;
import com.ticketing.event.web.dto.EventResponse;
import com.ticketing.event.web.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.Instant;

@RestController
@RequestMapping("/api/v1/events")
@Tag(name = "Events", description = "Events and their lifecycle")
public class EventController {
    private final EventApplicationService service;
    private final EventWebMapper mapper;

    public EventController(EventApplicationService service, EventWebMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @Operation(summary = "Create an event (DRAFT)")
    @PostMapping
    @PreAuthorize("hasAnyRole('ORGANIZER','ADMIN')")
    public ResponseEntity<EventResponse> create(@Valid @RequestBody EventRequest request, Authentication auth) {
        Event event = service.create(mapper.toCommand(request), CurrentUser.from(auth));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(event.getId()).toUri();
        return ResponseEntity.created(location).body(mapper.toResponse(event, 0));
    }

    @Operation(summary = "Search events (paged and filtered)")
    @GetMapping
    public PageResponse<EventResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) EventCategory category,
            @RequestParam(required = false) EventStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @PageableDefault(size = 20, sort = "schedule.startsAt", direction = Sort.Direction.ASC) Pageable pageable) {
        var criteria = new EventSearchCriteria(q, city, category, status, from, to);
        return PageResponse.of(service.search(criteria, pageable).map(mapper::toResponse));
    }

    @Operation(summary = "Events of the current organizer")
    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('ORGANIZER','ADMIN')")
    public PageResponse<EventResponse> mine(@PageableDefault(size = 20) Pageable pageable, Authentication auth) {
        return PageResponse.of(service.myEvents(CurrentUser.from(auth), pageable).map(mapper::toResponse));
    }

    @Operation(summary = "Get one event")
    @GetMapping("/{id}")
    public EventResponse get(@PathVariable Long id) {
        return mapper.toResponse(service.get(id));
    }

    @Operation(summary = "Update an event (only its organizer or ADMIN)")
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ORGANIZER','ADMIN')")
    public EventResponse update(@PathVariable Long id, @Valid @RequestBody EventRequest request, Authentication auth) {
        service.update(id, mapper.toCommand(request), CurrentUser.from(auth));
        return mapper.toResponse(service.get(id));
    }

    @Operation(summary = "Publish an event: DRAFT -> PUBLISHED, opens it for booking")
    @PostMapping("/{id}/publish")
    @PreAuthorize("hasAnyRole('ORGANIZER','ADMIN')")
    public EventResponse publish(@PathVariable Long id, Authentication auth) {
        service.publish(id, CurrentUser.from(auth));
        return mapper.toResponse(service.get(id));
    }

    @Operation(summary = "Cancel an event")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ORGANIZER','ADMIN')")
    public ResponseEntity<Void> cancel(@PathVariable Long id, Authentication auth) {
        service.cancel(id, CurrentUser.from(auth));
        return ResponseEntity.noContent().build();
    }
}
