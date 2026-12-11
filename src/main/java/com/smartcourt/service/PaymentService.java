package com.smartcourt.service;

import com.smartcourt.dto.request.MockPaymentCallbackRequest;
import com.smartcourt.dto.request.PaymentInitiateRequest;
import com.smartcourt.dto.response.PaymentResponse;
import com.smartcourt.entity.Booking;
import com.smartcourt.entity.Court;
import com.smartcourt.entity.Payment;
import com.smartcourt.entity.User;
import com.smartcourt.enums.BookingStatus;
import com.smartcourt.enums.CourtStatus;
import com.smartcourt.enums.PaymentStatus;
import com.smartcourt.enums.UserRole;
import com.smartcourt.enums.VenueStatus;
import com.smartcourt.exception.BadRequestException;
import com.smartcourt.exception.ResourceNotFoundException;
import com.smartcourt.repository.BookingRepository;
import com.smartcourt.repository.CourtRepository;
import com.smartcourt.repository.PaymentRepository;
import com.smartcourt.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final CourtRepository courtRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    /**
     * Khởi tạo giao dịch thanh toán mới cho đơn đang giữ chỗ (PENDING_PAYMENT).
     * Hỗ trợ retry: mỗi lần bấm thanh toán tạo một Payment record với transactionId riêng.
     */
    @Transactional
    public PaymentResponse initiatePayment(String userEmail, PaymentInitiateRequest request) {
        Booking booking = bookingRepository.findByBookingCode(request.getBookingCode().trim())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy đơn đặt sân với mã: " + request.getBookingCode()));

        if (!booking.getUser().getEmail().equals(userEmail)) {
            throw new BadRequestException("Bạn không có quyền thanh toán cho đơn đặt sân này");
        }
        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw new BadRequestException("Đơn đặt sân không ở trạng thái chờ thanh toán");
        }
        if (booking.getExpiredAt() == null || !booking.getExpiredAt().isAfter(LocalDateTime.now())) {
            throw new BadRequestException("Đơn đặt sân đã quá hạn giữ chỗ 5 phút, vui lòng đặt lại");
        }

        String transactionId = "TXN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();

        Payment payment = Payment.builder()
                .booking(booking)
                .transactionId(transactionId)
                .amount(booking.getTotalPrice())
                .paymentMethod(request.getPaymentMethod())
                .status(PaymentStatus.PENDING)
                .build();

        Payment saved = paymentRepository.save(payment);
        String mockPaymentUrl = "/api/payments/callback/mock?transactionId=" + transactionId;
        return PaymentResponse.from(saved, mockPaymentUrl);
    }

    /**
     * Xử lý webhook/callback từ cổng thanh toán (Mock).
     * - Idempotency: nếu Payment không còn PENDING thì trả về kết quả cũ, không xử lý trùng.
     * - Late Payment Hybrid: nếu đã hết hạn 5p, khóa sân kiểm tra trống thì khôi phục CONFIRMED,
     *   còn nếu đã bị người khác đặt thì chuyển REFUND_REQUIRED.
     */
    @Transactional
    public PaymentResponse handleMockCallback(MockPaymentCallbackRequest request) {
        Payment payment = paymentRepository.findByTransactionIdWithLock(request.getTransactionId().trim())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy giao dịch với mã: " + request.getTransactionId()));

        // Idempotency check: webhook gửi trùng -> trả kết quả đã xử lý trước đó
        if (payment.getStatus() != PaymentStatus.PENDING) {
            return PaymentResponse.from(payment);
        }

        String rawCallback = (request.getRawCallbackData() != null && !request.getRawCallbackData().isBlank())
                ? request.getRawCallbackData()
                : String.format("{\"transactionId\":\"%s\",\"success\":%s}",
                        payment.getTransactionId(), request.getSuccess());
        payment.setRawCallbackData(rawCallback);

        if (!Boolean.TRUE.equals(request.getSuccess())) {
            payment.setStatus(PaymentStatus.FAILED);
            return PaymentResponse.from(paymentRepository.save(payment));
        }

        LocalDateTime now = LocalDateTime.now();
        Booking booking = payment.getBooking();
        payment.setPaidAt(now);

        if (booking.getStatus() == BookingStatus.PENDING_PAYMENT
                && booking.getExpiredAt() != null
                && booking.getExpiredAt().isAfter(now)) {
            confirmBooking(payment, booking);
        } else if (booking.getStatus() == BookingStatus.CANCELLED
                || booking.getStatus() == BookingStatus.CONFIRMED) {
            payment.setStatus(PaymentStatus.REFUND_REQUIRED);
        } else {
            // Đơn đã hết hạn giữ chỗ (EXPIRED hoặc PENDING_PAYMENT quá expiredAt) -> Late Payment Hybrid
            handleLatePayment(payment, booking, now);
        }

        Payment savedPayment = paymentRepository.save(payment);

        if (savedPayment.getStatus() == PaymentStatus.SUCCESS) {
            emailService.sendBookingConfirmation(
                    booking.getUser().getEmail(),
                    booking.getUser().getFullName(),
                    booking.getBookingCode(),
                    booking.getCourt().getVenue().getName(),
                    booking.getCourt().getName(),
                    booking.getStartTime(),
                    booking.getEndTime(),
                    booking.getTotalPrice());
        } else if (savedPayment.getStatus() == PaymentStatus.REFUND_REQUIRED) {
            emailService.sendRefundRequiredNotice(
                    booking.getUser().getEmail(),
                    booking.getUser().getFullName(),
                    booking.getBookingCode(),
                    savedPayment.getTransactionId(),
                    savedPayment.getAmount());
        }

        return PaymentResponse.from(savedPayment);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentsByBookingCode(String userEmail, String bookingCode) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng"));

        Booking booking = bookingRepository.findByBookingCode(bookingCode)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn đặt sân với mã: " + bookingCode));

        if (!booking.getUser().getId().equals(user.getId()) && user.getRole() != UserRole.ADMIN) {
            throw new BadRequestException("Bạn không có quyền xem giao dịch của đơn này");
        }

        return paymentRepository.findByBookingIdOrderByCreatedAtDesc(booking.getId()).stream()
                .map(PaymentResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getRefundRequiredPayments() {
        return paymentRepository.findByStatusOrderByCreatedAtDesc(PaymentStatus.REFUND_REQUIRED).stream()
                .map(PaymentResponse::from)
                .toList();
    }

    @Transactional
    public PaymentResponse markPaymentRefunded(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giao dịch với ID: " + paymentId));

        if (payment.getStatus() != PaymentStatus.REFUND_REQUIRED) {
            throw new BadRequestException("Chỉ có thể xác nhận hoàn tiền cho giao dịch ở trạng thái REFUND_REQUIRED");
        }

        payment.setStatus(PaymentStatus.REFUNDED);
        Payment savedPayment = paymentRepository.save(payment);

        if (savedPayment.getStatus() == PaymentStatus.SUCCESS) {
            emailService.sendBookingConfirmation(
                    booking.getUser().getEmail(),
                    booking.getUser().getFullName(),
                    booking.getBookingCode(),
                    booking.getCourt().getVenue().getName(),
                    booking.getCourt().getName(),
                    booking.getStartTime(),
                    booking.getEndTime(),
                    booking.getTotalPrice());
        } else if (savedPayment.getStatus() == PaymentStatus.REFUND_REQUIRED) {
            emailService.sendRefundRequiredNotice(
                    booking.getUser().getEmail(),
                    booking.getUser().getFullName(),
                    booking.getBookingCode(),
                    savedPayment.getTransactionId(),
                    savedPayment.getAmount());
        }

        return PaymentResponse.from(savedPayment);
    }

    private void handleLatePayment(Payment payment, Booking booking, LocalDateTime now) {
        Court court = courtRepository.findByIdWithLock(booking.getCourt().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sân"));

        boolean slotFree = court.getVenue().getStatus() == VenueStatus.ACTIVE
                && court.getStatus() == CourtStatus.ACTIVE
                && !booking.getStartTime().isBefore(now)
                && bookingRepository.findActiveBookingsInRange(
                        court.getId(), booking.getStartTime(), booking.getEndTime(), now).isEmpty();

        if (slotFree) {
            confirmBooking(payment, booking);
        } else {
            payment.setStatus(PaymentStatus.REFUND_REQUIRED);
            if (booking.getStatus() == BookingStatus.PENDING_PAYMENT) {
                booking.setStatus(BookingStatus.EXPIRED);
                booking.setExpiredAt(null);
                bookingRepository.save(booking);
            }
        }
    }

    private void confirmBooking(Payment payment, Booking booking) {
        payment.setStatus(PaymentStatus.SUCCESS);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setExpiredAt(null);
        bookingRepository.save(booking);
    }
}
