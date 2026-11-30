package com.ticketing.event.application;

import com.ticketing.common.error.BusinessRuleException;
import com.ticketing.common.error.NotFoundException;
import com.ticketing.event.config.EventServiceProperties;
import com.ticketing.event.domain.Event;
import com.ticketing.event.domain.Money;
import com.ticketing.event.domain.SeatStatus;
import com.ticketing.event.domain.TestData;
import com.ticketing.event.persistence.EventRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.ticketing.event.domain.TestData.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SeatReservationServiceTest {
    @Mock
    EventRepository events;

    SimpleMeterRegistry meterRegistry;
    SeatReservationService service;
    final UUID booking = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        service = new SeatReservationService(events, new EventServiceProperties(100, 10, "KZT"),
                Clock.fixed(NOW, ZoneOffset.UTC), meterRegistry);
    }

    @Test
    void holdThenReleaseRestoresAvailability() {
        Event event = TestData.publishedEventWithSeats();
        when(events.findWithSeatsById(1L)).thenReturn(Optional.of(event));

        Money total = service.hold(booking, 1L, List.of(1L, 3L));
        service.release(booking, 1L, List.of(1L, 3L));

        assertThat(total.amount()).isEqualByComparingTo(new BigDecimal("200"));
        assertThat(event.getSeats()).allMatch(s -> s.getStatus() == SeatStatus.AVAILABLE);
        assertThat(meterRegistry.counter("ticketing.seats.held").count()).isEqualTo(2.0);
        assertThat(meterRegistry.counter("ticketing.seats.released").count()).isEqualTo(2.0);
    }

    @Test
    void holdUnknownEventFails() {
        when(events.findWithSeatsById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.hold(booking, 7L, List.of(1L))).isInstanceOf(NotFoundException.class);
    }

    @Test
    void holdOfUnknownSeatIsABusinessFailure() {
        when(events.findWithSeatsById(1L)).thenReturn(Optional.of(TestData.publishedEventWithSeats()));

        assertThatThrownBy(() -> service.hold(booking, 1L, List.of(999L))).isInstanceOf(BusinessRuleException.class);
    }
}
