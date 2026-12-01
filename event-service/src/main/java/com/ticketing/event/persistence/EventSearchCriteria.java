package com.ticketing.event.persistence;

import com.ticketing.event.domain.EventCategory;
import com.ticketing.event.domain.EventStatus;

import java.time.Instant;

public record EventSearchCriteria(String q, String city, EventCategory category,
                                  EventStatus status, Instant from, Instant to) {
}
