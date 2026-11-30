package com.ticketing.event.web.dto;

import com.ticketing.event.domain.EventCategory;
import com.ticketing.event.domain.EventStatus;

import java.time.Instant;
import java.util.UUID;

public record EventResponse(Long id, String title, String description, EventCategory category,
                            String venue, String city, Instant startsAt, Instant endsAt,
                            EventStatus status, UUID organizerId, long availableSeats) {
}
