package com.smartcourt.scheduler;

import com.smartcourt.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Dọn dẹp các đơn PENDING_PAYMENT đã quá hạn giữ chỗ 5 phút (lớp bảo vệ thứ 2).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BookingScheduler {

    private final BookingRepository bookingRepository;

    @Scheduled(fixedRate = 60000)
    @Transactional
    public void releaseExpiredBookings() {
        int expiredCount = bookingRepository.expirePendingBookings(LocalDateTime.now());
        if (expiredCount > 0) {
            log.info("Đã chuyển {} đơn đặt sân quá hạn giữ chỗ sang trạng thái EXPIRED", expiredCount);
        }
    }
}
