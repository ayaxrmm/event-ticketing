CREATE TABLE bookings (
                          id UUID PRIMARY KEY,
                          user_id UUID NOT NULL,
                          event_id BIGINT NOT NULL,
                          total_amount NUMERIC(19, 2) NOT NULL,
                          currency VARCHAR(3) NOT NULL,
                          status VARCHAR(20) NOT NULL,
                          cancellation_reason VARCHAR(255),
                          payment_id UUID,
                          created_at TIMESTAMPTZ NOT NULL,
                          updated_at TIMESTAMPTZ NOT NULL,
                          version BIGINT NOT NULL,

                          CONSTRAINT chk_booking_amount
                              CHECK (total_amount >= 0),

                          CONSTRAINT chk_booking_status
                              CHECK (status IN (
                                                'PENDING',
                                                'CONFIRMED',
                                                'CANCELLED'
                                  ))
);

CREATE TABLE booking_seats (
                               booking_id UUID NOT NULL,
                               seat_id BIGINT NOT NULL,

                               PRIMARY KEY (booking_id, seat_id),

                               CONSTRAINT fk_booking_seats
                                   FOREIGN KEY (booking_id)
                                       REFERENCES bookings(id)
                                       ON DELETE CASCADE
);

CREATE INDEX idx_bookings_user_id
    ON bookings(user_id);

CREATE INDEX idx_bookings_event_id
    ON bookings(event_id);

CREATE INDEX idx_bookings_status
    ON bookings(status);