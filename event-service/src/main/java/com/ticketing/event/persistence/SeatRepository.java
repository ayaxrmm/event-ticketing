package com.ticketing.event.persistence;

import com.ticketing.event.domain.Seat;
import com.ticketing.event.domain.SeatStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface SeatRepository extends JpaRepository<Seat, Long> {
    @Query("select s from Seat s where s.event.id = :eventId order by s.section, s.rowLabel, s.number")
    List<Seat> findByEvent(@Param("eventId") Long eventId);

    @Query("""
            select s from Seat s where s.event.id = :eventId and s.status = :status
            order by s.section, s.rowLabel, s.number""")
    List<Seat> findByEventAndStatus(@Param("eventId") Long eventId, @Param("status") SeatStatus status);

    @Query("select s from Seat s where s.event.id = :eventId and s.id in :ids")
    List<Seat> findByEventAndIds(@Param("eventId") Long eventId, @Param("ids") Collection<Long> ids);

    @Query("""
            select s.event.id as eventId, count(s) as available
            from Seat s
            where s.event.id in :eventIds and s.status = com.ticketing.event.domain.SeatStatus.AVAILABLE
            group by s.event.id""")
    List<AvailableSeatsView> countAvailableByEventIds(@Param("eventIds") Collection<Long> eventIds);

    long countByEventIdAndStatus(Long eventId, SeatStatus status);

    interface AvailableSeatsView {
        Long getEventId();

        Long getAvailable();
    }
}
