package com.ticketing.common.kafka;

public final class KafkaTopics {
    public static final String BOOKING_EVENTS = "booking-events";
    public static final String SEAT_EVENTS = "seat-events";
    public static final String PAYMENT_EVENTS = "payment-events";
    public static final String DLT_SUFFIX = ".DLT";

    private KafkaTopics() {
    }
}
