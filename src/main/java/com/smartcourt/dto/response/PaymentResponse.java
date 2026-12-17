package com.smartcourt.dto.response;

import com.smartcourt.entity.Payment;
import com.smartcourt.enums.BookingStatus;
import com.smartcourt.enums.PaymentMethod;
import com.smartcourt.enums.PaymentStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class PaymentResponse {

    private Long id;
    private String bookingCode;
    private BookingStatus bookingStatus;
    private String transactionId;
    private BigDecimal amount;
    private PaymentMethod paymentMethod;
    private PaymentStatus status;
    private LocalDateTime paidAt;
    private String paymentUrl;
    private LocalDateTime createdAt;

    public static PaymentResponse from(Payment entity) {
        return from(entity, null);
    }

    public static PaymentResponse from(Payment entity, String paymentUrl) {
        return PaymentResponse.builder()
                .id(entity.getId())
                .bookingCode(entity.getBooking().getBookingCode())
                .bookingStatus(entity.getBooking().getStatus())
                .transactionId(entity.getTransactionId())
                .amount(entity.getAmount())
                .paymentMethod(entity.getPaymentMethod())
                .status(entity.getStatus())
                .paidAt(entity.getPaidAt())
                .paymentUrl(paymentUrl)
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
