package com.ticketing.event.domain;

import com.ticketing.common.error.BusinessRuleException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Entity
@Table(name = "events")
public class Event {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "organizer_id", nullable = false)
    private UUID organizerId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EventCategory category;

    @Column(nullable = false, length = 200)
    private String venue;

    @Column(nullable = false, length = 100)
    private String city;

    @Embedded
    private TimeRange schedule;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EventStatus status = EventStatus.DRAFT;

    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Seat> seats = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Version
    private long version;

    protected Event() {
    }

    public Event(UUID organizerId, String title, String description, EventCategory category,
                 String venue, String city, TimeRange schedule, Instant now) {
        if (organizerId == null) {
            throw new IllegalArgumentException("Organizer is required");
        }
        if (schedule.hasStartedAt(now)) {
            throw new BusinessRuleException("An event cannot be created in the past");
        }
        this.organizerId = organizerId;
        this.title = title;
        this.description = description;
        this.category = category;
        this.venue = venue;
        this.city = city;
        this.schedule = schedule;
        this.createdAt = now;
    }

    public void updateDetails(String title, String description, EventCategory category,
                              String venue, String city, TimeRange schedule, Instant now) {
        ensureChangeable(now);
        if (status == EventStatus.PUBLISHED && !this.schedule.equals(schedule)) {
            throw new BusinessRuleException("The date of a published event cannot be changed");
        }
        if (schedule.hasStartedAt(now)) {
            throw new BusinessRuleException("An event cannot be moved to the past");
        }
        this.title = title;
        this.description = description;
        this.category = category;
        this.venue = venue;
        this.city = city;
        this.schedule = schedule;
    }

    public void publish(Instant now) {
        if (status != EventStatus.DRAFT) {
            throw new BusinessRuleException("Only a DRAFT event can be published, current status is " + status);
        }
        if (seats.isEmpty()) {
            throw new BusinessRuleException("An event without seats cannot be published");
        }
        if (schedule.hasStartedAt(now)) {
            throw new BusinessRuleException("An event that has already started cannot be published");
        }
        this.status = EventStatus.PUBLISHED;
    }

    public void cancel(Instant now) {
        ensureChangeable(now);
        if (seats.stream().anyMatch(s -> s.getStatus() == SeatStatus.SOLD)) {
            throw new BusinessRuleException("An event with sold tickets cannot be cancelled");
        }
        this.status = EventStatus.CANCELLED;
    }

    public List<Seat> addSeatBlock(String section, int rows, int seatsPerRow, Money price, int maxSeatsPerEvent) {
        if (status != EventStatus.DRAFT) {
            throw new BusinessRuleException("Seats can only be added while the event is a DRAFT");
        }
        if (rows < 1 || rows > 26 || seatsPerRow < 1) {
            throw new IllegalArgumentException("Rows must be 1..26 and seatsPerRow at least 1");
        }
        if (seats.size() + rows * seatsPerRow > maxSeatsPerEvent) {
            throw new BusinessRuleException("An event may have at most " + maxSeatsPerEvent + " seats");
        }
        List<Seat> created = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            String rowLabel = String.valueOf((char) ('A' + r));
            for (int n = 1; n <= seatsPerRow; n++) {
                final int number = n;
                if (seats.stream().anyMatch(s -> s.samePlaceAs(section, rowLabel, number))) {
                    throw new BusinessRuleException("Seat " + section + "-" + rowLabel + n + " already exists");
                }
                Seat seat = new Seat(this, section, rowLabel, n, price);
                seats.add(seat);
                created.add(seat);
            }
        }
        return created;
    }

    public Money holdSeats(UUID bookingId, Collection<Long> seatIds, int maxSeatsPerBooking, Instant now) {
        if (status != EventStatus.PUBLISHED) {
            throw new BusinessRuleException("Event " + id + " is not open for booking (status " + status + ")");
        }
        if (schedule.hasStartedAt(now)) {
            throw new BusinessRuleException("Event " + id + " has already started");
        }
        if (seatIds == null || seatIds.isEmpty()) {
            throw new BusinessRuleException("At least one seat must be selected");
        }
        if (seatIds.size() > maxSeatsPerBooking) {
            throw new BusinessRuleException("At most " + maxSeatsPerBooking + " seats per booking");
        }
        List<Seat> requested = findSeats(seatIds);

        for (Seat seat : requested) {
            boolean alreadyMine = seat.getStatus() == SeatStatus.HELD && bookingId.equals(seat.getBookingId());
            if (!seat.isAvailable() && !alreadyMine) {
                throw new BusinessRuleException("Seat " + seat.label() + " is not available");
            }
        }
        Money total = Money.zero(requested.get(0).getPrice().currency());
        for (Seat seat : requested) {
            seat.hold(bookingId);
            total = total.plus(seat.getPrice());
        }
        return total;
    }

    public void sellSeats(UUID bookingId, Collection<Long> seatIds) {
        findSeats(seatIds).forEach(seat -> seat.sell(bookingId));
    }

    public int releaseSeats(UUID bookingId, Collection<Long> seatIds) {
        int released = 0;
        for (Seat seat : findSeats(seatIds)) {
            if (seat.release(bookingId)) {
                released++;
            }
        }
        return released;
    }

    public boolean isOwnedBy(UUID userId) {
        return organizerId.equals(userId);
    }

    public long availableSeatCount() {
        return seats.stream().filter(Seat::isAvailable).count();
    }

    private List<Seat> findSeats(Collection<Long> seatIds) {
        Map<Long, Seat> byId = seats.stream().collect(Collectors.toMap(Seat::getId, Function.identity()));
        List<Seat> result = new ArrayList<>();
        for (Long seatId : seatIds) {
            Seat seat = byId.get(seatId);
            if (seat == null) {
                throw new BusinessRuleException("Seat " + seatId + " does not belong to event " + id);
            }
            result.add(seat);
        }
        return result;
    }

    private void ensureChangeable(Instant now) {
        if (status == EventStatus.CANCELLED) {
            throw new BusinessRuleException("Event " + id + " is cancelled");
        }
        if (schedule.hasStartedAt(now)) {
            throw new BusinessRuleException("Event " + id + " has already started");
        }
    }

    public Long getId() {
        return id;
    }

    public UUID getOrganizerId() {
        return organizerId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public EventCategory getCategory() {
        return category;
    }

    public String getVenue() {
        return venue;
    }

    public String getCity() {
        return city;
    }

    public TimeRange getSchedule() {
        return schedule;
    }

    public EventStatus getStatus() {
        return status;
    }

    public List<Seat> getSeats() {
        return Collections.unmodifiableList(seats);
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public long getVersion() {
        return version;
    }

    void assignIdForTest(Long id) {
        this.id = id;
    }
}
