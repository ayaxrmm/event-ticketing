package com.ticketing.event.application;

import com.ticketing.common.error.ForbiddenException;
import com.ticketing.common.error.NotFoundException;
import com.ticketing.common.security.CurrentUser;
import com.ticketing.event.config.EventServiceProperties;
import com.ticketing.event.domain.Event;
import com.ticketing.event.domain.EventCategory;
import com.ticketing.event.domain.EventStatus;
import com.ticketing.event.domain.TestData;
import com.ticketing.event.persistence.EventRepository;
import com.ticketing.event.persistence.SeatRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static com.ticketing.event.domain.TestData.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventApplicationServiceTest {
    @Mock
    EventRepository events;
    @Mock
    SeatRepository seats;

    SimpleMeterRegistry meterRegistry;
    EventApplicationService service;

    final CurrentUser organizer = new CurrentUser(TestData.ORGANIZER, false);
    final CurrentUser stranger = new CurrentUser(TestData.OTHER_USER, false);
    final CurrentUser admin = new CurrentUser(TestData.OTHER_USER, true);

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        service = new EventApplicationService(events, seats, new EventServiceProperties(100, 10, "KZT"),
                Clock.fixed(NOW, ZoneOffset.UTC), meterRegistry);
    }

    @Test
    void createStoresEventOwnedByCaller() {
        when(events.save(any(Event.class))).thenAnswer(inv -> inv.getArgument(0));
        var cmd = new CreateEventCommand("Concert", null, EventCategory.CONCERT, "Arena", "Almaty",
                NOW.plus(10, ChronoUnit.DAYS), NOW.plus(10, ChronoUnit.DAYS).plus(2, ChronoUnit.HOURS));

        Event created = service.create(cmd, organizer);

        assertThat(created.getOrganizerId()).isEqualTo(TestData.ORGANIZER);
        assertThat(created.getStatus()).isEqualTo(EventStatus.DRAFT);
    }

    @Test
    void strangerCannotPublishSomeoneElsesEvent() {
        when(events.findWithSeatsById(1L)).thenReturn(Optional.of(TestData.draftEventWithSeats()));

        assertThatThrownBy(() -> service.publish(1L, stranger)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void adminCanPublishAnyEventAndMetricIsCounted() {
        when(events.findWithSeatsById(1L)).thenReturn(Optional.of(TestData.draftEventWithSeats()));

        Event published = service.publish(1L, admin);

        assertThat(published.getStatus()).isEqualTo(EventStatus.PUBLISHED);
        assertThat(meterRegistry.counter("ticketing.events.published").count()).isEqualTo(1.0);
    }

    @Test
    void getUnknownEventThrowsNotFound() {
        when(events.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(99L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void cancelBySomeoneElseDoesNotChangeTheEvent() {
        Event event = TestData.draftEventWithSeats();
        when(events.findWithSeatsById(1L)).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> service.cancel(1L, stranger)).isInstanceOf(ForbiddenException.class);
        assertThat(event.getStatus()).isEqualTo(EventStatus.DRAFT);
        verify(events, never()).save(any());
    }
}
