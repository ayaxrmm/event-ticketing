package com.ticketing.event.domain;

import com.ticketing.common.error.BusinessRuleException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static com.ticketing.event.domain.TestData.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EventTest {
    private final UUID booking = UUID.randomUUID();

    @Test
    void cannotPublishEventWithoutSeats() {
        Event event = TestData.draftEvent();

        assertThatThrownBy(() -> event.publish(NOW))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("without seats");
    }

    @Test
    void publishMovesDraftToPublished() {
        Event event = TestData.draftEventWithSeats();

        event.publish(NOW);

        assertThat(event.getStatus()).isEqualTo(EventStatus.PUBLISHED);
    }

    @Test
    void cannotPublishAfterEventStarted() {
        Event event = TestData.draftEventWithSeats();

        assertThatThrownBy(() -> event.publish(NOW.plus(60, ChronoUnit.DAYS)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void cannotAddSeatsAfterPublishing() {
        Event event = TestData.publishedEventWithSeats();

        assertThatThrownBy(() -> event.addSeatBlock("B", 1, 2, Money.of(BigDecimal.TEN, "KZT"), 100))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void cannotAddTheSameSeatTwice() {
        Event event = TestData.draftEventWithSeats();

        assertThatThrownBy(() -> event.addSeatBlock("A", 1, 1, Money.of(BigDecimal.TEN, "KZT"), 100))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void seatMapCannotExceedMaximum() {
        Event event = TestData.draftEvent();

        assertThatThrownBy(() -> event.addSeatBlock("A", 2, 10, Money.of(BigDecimal.TEN, "KZT"), 15))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void holdSeatsReturnsTotalPriceAndMarksSeatsHeld() {
        Event event = TestData.publishedEventWithSeats();

        Money total = event.holdSeats(booking, List.of(1L, 2L), 10, NOW);

        assertThat(total).isEqualTo(Money.of(new BigDecimal("200"), "KZT"));
        assertThat(event.getSeats().get(0).getStatus()).isEqualTo(SeatStatus.HELD);
        assertThat(event.getSeats().get(0).getBookingId()).isEqualTo(booking);
        assertThat(event.availableSeatCount()).isEqualTo(1);
    }

    @Test
    void cannotHoldSeatTakenByAnotherBooking_andNothingIsChanged() {
        Event event = TestData.publishedEventWithSeats();
        event.holdSeats(UUID.randomUUID(), List.of(2L), 10, NOW);

        assertThatThrownBy(() -> event.holdSeats(booking, List.of(1L, 2L), 10, NOW))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("not available");
        assertThat(event.getSeats().get(0).getStatus()).isEqualTo(SeatStatus.AVAILABLE);
    }

    @Test
    void holdingTwiceForTheSameBookingIsIdempotent() {
        Event event = TestData.publishedEventWithSeats();
        event.holdSeats(booking, List.of(1L), 10, NOW);

        event.holdSeats(booking, List.of(1L), 10, NOW);

        assertThat(event.getSeats().get(0).getStatus()).isEqualTo(SeatStatus.HELD);
    }

    @Test
    void cannotHoldSeatsOfDraftEvent() {
        Event event = TestData.draftEventWithSeats();

        assertThatThrownBy(() -> event.holdSeats(booking, List.of(1L), 10, NOW))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void cannotHoldMoreSeatsThanAllowedPerBooking() {
        Event event = TestData.publishedEventWithSeats();

        assertThatThrownBy(() -> event.holdSeats(booking, List.of(1L, 2L, 3L), 2, NOW))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("At most 2");
    }

    @Test
    void releaseGivesBackOnlySeatsOfThatBooking() {
        Event event = TestData.publishedEventWithSeats();
        UUID other = UUID.randomUUID();
        event.holdSeats(booking, List.of(1L), 10, NOW);
        event.holdSeats(other, List.of(2L), 10, NOW);

        int released = event.releaseSeats(booking, List.of(1L, 2L));

        assertThat(released).isEqualTo(1);
        assertThat(event.getSeats().get(0).getStatus()).isEqualTo(SeatStatus.AVAILABLE);
        assertThat(event.getSeats().get(1).getStatus()).isEqualTo(SeatStatus.HELD);
    }

    @Test
    void sellRequiresSeatHeldBySameBooking() {
        Event event = TestData.publishedEventWithSeats();
        event.holdSeats(booking, List.of(1L), 10, NOW);

        event.sellSeats(booking, List.of(1L));

        assertThat(event.getSeats().get(0).getStatus()).isEqualTo(SeatStatus.SOLD);
        assertThatThrownBy(() -> event.sellSeats(UUID.randomUUID(), List.of(2L)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void cancellingAPaidBookingFreesItsSoldSeats() {
        Event event = TestData.publishedEventWithSeats();
        event.holdSeats(booking, List.of(1L, 2L), 10, NOW);
        event.sellSeats(booking, List.of(1L, 2L));

        int released = event.releaseSeats(booking, List.of(1L, 2L));

        assertThat(released).isEqualTo(2);
        assertThat(event.availableSeatCount()).isEqualTo(3);
        assertThat(event.getSeats().get(0).getBookingId()).isNull();
    }

    @Test
    void releasingTwiceIsIdempotent() {
        Event event = TestData.publishedEventWithSeats();
        event.holdSeats(booking, List.of(1L), 10, NOW);
        event.releaseSeats(booking, List.of(1L));

        assertThat(event.releaseSeats(booking, List.of(1L))).isZero();
    }

    @Test
    void cannotCancelEventWithSoldTickets() {
        Event event = TestData.publishedEventWithSeats();
        event.holdSeats(booking, List.of(1L), 10, NOW);
        event.sellSeats(booking, List.of(1L));

        assertThatThrownBy(() -> event.cancel(NOW)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void timeRangeMustStartBeforeItEnds() {
        assertThatThrownBy(() -> TimeRange.of(NOW, NOW)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void moneyRejectsNegativeAmounts() {
        assertThatThrownBy(() -> Money.of(new BigDecimal("-1"), "KZT")).isInstanceOf(IllegalArgumentException.class);
    }
}
