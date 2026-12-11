package com.smartcourt.repository;

import com.smartcourt.entity.Booking;
import com.smartcourt.enums.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    long countByCourtIdAndStatusAndStartTimeAfter(Long courtId, BookingStatus status, LocalDateTime time);

    /**
     * Lấy các booking đang chiếm chỗ của 1 sân trong khoảng [rangeStart, rangeEnd):
     * - Đã xác nhận (CONFIRMED), hoặc
     * - Đang giữ chỗ (PENDING_PAYMENT) và chưa hết hạn (expiredAt > now).
     */
    @Query("""
            SELECT b FROM Booking b
            WHERE b.court.id = :courtId
              AND b.startTime < :rangeEnd
              AND b.endTime > :rangeStart
              AND (b.status = com.smartcourt.enums.BookingStatus.CONFIRMED
                   OR (b.status = com.smartcourt.enums.BookingStatus.PENDING_PAYMENT AND b.expiredAt > :now))
            ORDER BY b.startTime ASC
            """)
    List<Booking> findActiveBookingsInRange(
            @Param("courtId") Long courtId,
            @Param("rangeStart") LocalDateTime rangeStart,
            @Param("rangeEnd") LocalDateTime rangeEnd,
            @Param("now") LocalDateTime now);
}
