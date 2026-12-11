package com.smartcourt.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Async
    public void sendBookingConfirmation(String toEmail, String userName, String bookingCode,
                                        String venueName, String courtName,
                                        LocalDateTime startTime, LocalDateTime endTime,
                                        BigDecimal totalPrice) {
        String subject = "[SmartCourt] Xác nhận đặt sân thành công - " + bookingCode;
        String body = String.format("""
                Xin chào %s,

                Đơn đặt sân của bạn đã được xác nhận thành công!
                - Mã đơn: %s
                - Cơ sở: %s
                - Sân: %s
                - Thời gian: %s đến %s
                - Tổng tiền: %s VND

                Cảm ơn bạn đã sử dụng SmartCourt!
                """,
                userName, bookingCode, venueName, courtName,
                startTime.format(TIME_FORMATTER), endTime.format(TIME_FORMATTER),
                totalPrice.toPlainString());

        sendEmail(toEmail, subject, body);
    }

    @Async
    public void sendRefundRequiredNotice(String toEmail, String userName, String bookingCode,
                                         String transactionId, BigDecimal amount) {
        String subject = "[SmartCourt] Thông báo hoàn tiền giao dịch - " + bookingCode;
        String body = String.format("""
                Xin chào %s,

                Giao dịch %s (%s VND) cho đơn %s được thanh toán sau khi hết thời gian giữ chỗ 5 phút và khung giờ đã có người khác đặt.
                Hệ thống đã ghi nhận yêu cầu hoàn tiền (REFUND_REQUIRED). Bộ phận hỗ trợ sẽ xử lý hoàn tiền cho bạn trong thời gian sớm nhất.

                Xin lỗi vì sự bất tiện này!
                """,
                userName, transactionId, amount.toPlainString(), bookingCode);

        sendEmail(toEmail, subject, body);
    }

    @Async
    public void sendBookingReminder(String toEmail, String userName, String bookingCode,
                                    String venueName, String courtName,
                                    LocalDateTime startTime, LocalDateTime endTime) {
        String subject = "[SmartCourt] Nhắc lịch chơi sân sắp tới - " + bookingCode;
        String body = String.format("""
                Xin chào %s,

                Bạn có lịch chơi sân sắp bắt đầu trong vòng 1 giờ tới:
                - Mã đơn: %s
                - Cơ sở: %s
                - Sân: %s
                - Thời gian: %s đến %s

                Chúc bạn có buổi chơi vui vẻ!
                """,
                userName, bookingCode, venueName, courtName,
                startTime.format(TIME_FORMATTER), endTime.format(TIME_FORMATTER));

        sendEmail(toEmail, subject, body);
    }

    private void sendEmail(String to, String subject, String body) {
        if (mailUsername == null || mailUsername.isBlank()) {
            log.info("[MOCK EMAIL] To: {} | Subject: {}\n{}", to, subject, body);
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(mailUsername);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("Đã gửi email tới {} với tiêu đề: {}", to, subject);
        } catch (Exception ex) {
            log.error("Gửi email thất bại tới {}: {}", to, ex.getMessage());
        }
    }
}
