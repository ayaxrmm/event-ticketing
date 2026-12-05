package com.ticketing.booking.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(
    name = "booking_items",
    uniqueConstraints = @UniqueConstraint(
        columnNames = {"booking_id", "seat_id"}
    )
)
public class BookingItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Column(name = "seat_id", nullable = false)
    private Long seatId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal price;

    protected BookingItem() {
    }

    public BookingItem(Booking booking,
                       Long seatId,
                       BigDecimal price) {
        this.booking = booking;
        this.seatId = seatId;
        this.price = price;
    }

    public Long getId() {
        return id;
    }

    public Booking getBooking() {
        return booking;
    }

    public Long getSeatId() {
        return seatId;
    }

    public BigDecimal getPrice() {
        return price;
    }
}
