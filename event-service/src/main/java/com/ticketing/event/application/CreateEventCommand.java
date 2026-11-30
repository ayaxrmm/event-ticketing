package com.ticketing.event.application;

import com.ticketing.event.domain.EventCategory;

import java.time.Instant;

public record CreateEventCommand(String title, String description, EventCategory category,
                                 String venue, String city, Instant startsAt, Instant endsAt) {
}
