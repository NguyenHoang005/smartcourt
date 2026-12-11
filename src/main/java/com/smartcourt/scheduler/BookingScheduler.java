package com.smartcourt.scheduler;

import com.smartcourt.entity.Booking;
import com.smartcourt.repository.BookingRepository;
import com.smartcourt.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Các tác vụ chạy nền cho Booking:
 * 1. Dọn dẹp đơn PENDING_PAYMENT quá hạn giữ chỗ 5 phút (lớp bảo vệ thứ 2).
 * 2. Gửi email nhắc lịch chơi sân trước 60 phút (chống gửi trùng bằng reminderSent).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BookingScheduler {

    private static final int REMINDER_WINDOW_MINUTES = 60;

    private final BookingRepository bookingRepository;
    private final EmailService emailService;

    @Scheduled(fixedRate = 60000)
    @Transactional
    public void releaseExpiredBookings() {
        int expiredCount = bookingRepository.expirePendingBookings(LocalDateTime.now());
        if (expiredCount > 0) {
            log.info("Đã chuyển {} đơn đặt sân quá hạn giữ chỗ sang trạng thái EXPIRED", expiredCount);
        }
    }

    @Scheduled(fixedRate = 60000)
    @Transactional
    public void sendUpcomingBookingReminders() {
        LocalDateTime now = LocalDateTime.now();
        List<Booking> bookings = bookingRepository.findBookingsNeedingReminder(
                now, now.plusMinutes(REMINDER_WINDOW_MINUTES));

        if (bookings.isEmpty()) {
            return;
        }

        for (Booking booking : bookings) {
            emailService.sendBookingReminder(
                    booking.getUser().getEmail(),
                    booking.getUser().getFullName(),
                    booking.getBookingCode(),
                    booking.getCourt().getVenue().getName(),
                    booking.getCourt().getName(),
                    booking.getStartTime(),
                    booking.getEndTime());
            booking.setReminderSent(true);
        }

        bookingRepository.saveAll(bookings);
        log.info("Đã kích hoạt gửi email nhắc lịch cho {} đơn đặt sân sắp tới", bookings.size());
    }
}
