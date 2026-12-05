package com.ticketing.booking.domain;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private Long eventId;

    @OneToMany(
            mappedBy = "booking",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @OrderBy("seatId ASC")
    private List<BookingItem> items = new ArrayList<>();

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal totalAmount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status;

    private String cancellationReason;

    private UUID paymentId;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;

    protected Booking() {
    }

    public Booking(UUID userId,
                   Long eventId,
                   Map<Long, BigDecimal> seatPrices,
                   BigDecimal totalAmount,
                   String currency) {

        this.id = UUID.randomUUID();
        this.userId = userId;
        this.eventId = eventId;
        seatPrices.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> this.items.add(
                        new BookingItem(
                                this,
                                entry.getKey(),
                                entry.getValue()
                        )
                ));
        this.totalAmount = totalAmount;
        this.currency = currency;
        this.status = BookingStatus.PENDING;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void confirm(UUID paymentId) {
        if (status != BookingStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending bookings can be confirmed"
            );
        }

        this.paymentId = paymentId;
        this.status = BookingStatus.CONFIRMED;
        this.updatedAt = Instant.now();
    }

    public void cancel(String reason) {
        if (status == BookingStatus.CANCELLED) {
            return;
        }

        this.status = BookingStatus.CANCELLED;
        this.cancellationReason = reason;
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public Long getEventId() {
        return eventId;
    }

    public List<Long> getSeatIds() {
        return items.stream()
                .map(BookingItem::getSeatId)
                .toList();
    }

    public List<BookingItem> getItems() {
        return List.copyOf(items);
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public String getCurrency() {
        return currency;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public String getCancellationReason() {
        return cancellationReason;
    }

    public UUID getPaymentId() {
        return paymentId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }
}