package com.smartcourt.controller;

import com.smartcourt.dto.request.MockPaymentCallbackRequest;
import com.smartcourt.dto.request.PaymentInitiateRequest;
import com.smartcourt.dto.response.ApiResponse;
import com.smartcourt.dto.response.PaymentResponse;
import com.smartcourt.enums.PaymentStatus;
import com.smartcourt.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    /** USER/ADMIN — Khởi tạo giao dịch thanh toán cho booking PENDING_PAYMENT. */
    @PostMapping("/api/payments/initiate")
    public ResponseEntity<ApiResponse<PaymentResponse>> initiatePayment(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody PaymentInitiateRequest request) {
        PaymentResponse response = paymentService.initiatePayment(userDetails.getUsername(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Khởi tạo giao dịch thanh toán thành công", response));
    }

    /** PUBLIC — Webhook/Callback giả lập từ cổng thanh toán. */
    @PostMapping("/api/payments/callback/mock")
    public ResponseEntity<ApiResponse<PaymentResponse>> mockCallback(
            @Valid @RequestBody MockPaymentCallbackRequest request) {
        PaymentResponse response = paymentService.handleMockCallback(request);

        String message = switch (response.getStatus()) {
            case SUCCESS -> "Thanh toán thành công, đơn đặt sân đã được xác nhận";
            case REFUND_REQUIRED -> "Thanh toán muộn và khung giờ đã có người khác đặt, giao dịch cần hoàn tiền";
            case FAILED -> "Thanh toán thất bại, bạn có thể thử thanh toán lại nếu vẫn trong thời gian giữ chỗ";
            default -> "Đã xử lý callback giao dịch";
        };

        return ResponseEntity.ok(ApiResponse.success(message, response));
    }

    /** USER/ADMIN — Xem lịch sử thanh toán của 1 đơn đặt sân. */
    @GetMapping("/api/payments/booking/{bookingCode}")
    public ResponseEntity<ApiResponse<List<PaymentResponse>>> getPaymentsByBookingCode(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String bookingCode) {
        return ResponseEntity.ok(ApiResponse.success(
                paymentService.getPaymentsByBookingCode(userDetails.getUsername(), bookingCode)));
    }

    /** ADMIN — Danh sách các giao dịch thanh toán muộn cần hoàn tiền. */
    @GetMapping("/api/admin/payments/refund-required")
    public ResponseEntity<ApiResponse<List<PaymentResponse>>> getRefundRequiredPayments() {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getRefundRequiredPayments()));
    }

    /** ADMIN — Đánh dấu đã hoàn tiền cho khách. */
    @PatchMapping("/api/admin/payments/{id}/refund")
    public ResponseEntity<ApiResponse<PaymentResponse>> markPaymentRefunded(@PathVariable Long id) {
        PaymentResponse response = paymentService.markPaymentRefunded(id);
        return ResponseEntity.ok(ApiResponse.success("Xác nhận hoàn tiền thành công", response));
    }
}
