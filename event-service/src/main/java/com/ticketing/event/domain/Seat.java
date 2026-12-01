package com.ticketing.event.domain;

import com.ticketing.common.error.BusinessRuleException;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.util.UUID;

@Entity
@Table(name = "seats")
public class Seat {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id")
    private Event event;

    @Column(nullable = false, length = 20)
    private String section;

    @Column(name = "row_label", nullable = false, length = 5)
    private String rowLabel;

    @Column(name = "seat_number", nullable = false)
    private int number;

    @Embedded
    private Money price;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SeatStatus status = SeatStatus.AVAILABLE;

    @Column(name = "booking_id")
    private UUID bookingId;

    @Version
    private long version;

    protected Seat() {
    }

    Seat(Event event, String section, String rowLabel, int number, Money price) {
        this.event = event;
        this.section = section;
        this.rowLabel = rowLabel;
        this.number = number;
        this.price = price;
    }

    void hold(UUID bookingId) {
        if (status == SeatStatus.HELD && bookingId.equals(this.bookingId)) {
            return;
        }
        if (status != SeatStatus.AVAILABLE) {
            throw new BusinessRuleException("Seat " + label() + " is not available");
        }
        this.status = SeatStatus.HELD;
        this.bookingId = bookingId;
    }

    void sell(UUID bookingId) {
        if (status == SeatStatus.SOLD && bookingId.equals(this.bookingId)) {
            return;
        }
        if (status != SeatStatus.HELD || !bookingId.equals(this.bookingId)) {
            throw new BusinessRuleException("Seat " + label() + " is not held by booking " + bookingId);
        }
        this.status = SeatStatus.SOLD;
    }

    boolean release(UUID bookingId) {
        if (status != SeatStatus.AVAILABLE && bookingId.equals(this.bookingId)) {
            this.status = SeatStatus.AVAILABLE;
            this.bookingId = null;
            return true;
        }
        return false;
    }

    boolean samePlaceAs(String section, String rowLabel, int number) {
        return this.section.equals(section) && this.rowLabel.equals(rowLabel) && this.number == number;
    }

    public String label() {
        return section + "-" + rowLabel + number;
    }

    public boolean isAvailable() {
        return status == SeatStatus.AVAILABLE;
    }

    public Long getId() {
        return id;
    }

    public Event getEvent() {
        return event;
    }

    public String getSection() {
        return section;
    }

    public String getRowLabel() {
        return rowLabel;
    }

    public int getNumber() {
        return number;
    }

    public Money getPrice() {
        return price;
    }

    public SeatStatus getStatus() {
        return status;
    }

    public UUID getBookingId() {
        return bookingId;
    }

    public long getVersion() {
        return version;
    }

    void assignIdForTest(Long id) {
        this.id = id;
    }
}
