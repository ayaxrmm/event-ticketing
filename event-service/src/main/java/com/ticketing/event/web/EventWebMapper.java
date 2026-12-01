package com.ticketing.event.web;

import com.ticketing.event.application.AddSeatsCommand;
import com.ticketing.event.application.CreateEventCommand;
import com.ticketing.event.application.EventSummary;
import com.ticketing.event.application.SeatAvailability;
import com.ticketing.event.domain.Event;
import com.ticketing.event.domain.Money;
import com.ticketing.event.domain.Seat;
import com.ticketing.event.web.dto.AddSeatsRequest;
import com.ticketing.event.web.dto.EventRequest;
import com.ticketing.event.web.dto.EventResponse;
import com.ticketing.event.web.dto.SeatAvailabilityResponse;
import com.ticketing.event.web.dto.SeatResponse;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class EventWebMapper {
    public CreateEventCommand toCommand(EventRequest r) {
        return new CreateEventCommand(r.title(), r.description(), r.category(),
                r.venue(), r.city(), r.startsAt(), r.endsAt());
    }

    public AddSeatsCommand toCommand(AddSeatsRequest r) {
        return new AddSeatsCommand(r.section(), r.rows(), r.seatsPerRow(), r.price(), r.currency());
    }

    public EventResponse toResponse(Event e, long availableSeats) {
        return new EventResponse(e.getId(), e.getTitle(), e.getDescription(), e.getCategory(),
                e.getVenue(), e.getCity(), e.getSchedule().startsAt(), e.getSchedule().endsAt(),
                e.getStatus(), e.getOrganizerId(), availableSeats);
    }

    public EventResponse toResponse(EventSummary s) {
        return toResponse(s.event(), s.availableSeats());
    }

    public SeatResponse toResponse(Seat s) {
        return new SeatResponse(s.getId(), s.getSection(), s.getRowLabel(), s.getNumber(), s.label(),
                s.getPrice().amount(), s.getPrice().currency(), s.getStatus());
    }

    public List<SeatResponse> toSeatResponses(List<Seat> seats) {
        return seats.stream().map(this::toResponse).toList();
    }

    public SeatAvailabilityResponse toResponse(SeatAvailability a) {
        String currency = a.seats().isEmpty() ? null : a.seats().get(0).getPrice().currency();
        BigDecimal total = a.seats().stream().map(Seat::getPrice)
                .reduce(Money::plus).map(Money::amount).orElse(BigDecimal.ZERO);
        return new SeatAvailabilityResponse(a.eventId(), a.eventStatus(), a.allAvailable(),
                total, currency, toSeatResponses(a.seats()));
    }
}
