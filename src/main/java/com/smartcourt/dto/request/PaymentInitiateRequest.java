package com.smartcourt.dto.request;

import com.smartcourt.enums.PaymentMethod;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PaymentInitiateRequest {

    @NotBlank(message = "Mã đơn đặt sân không được để trống")
    private String bookingCode;

    @NotNull(message = "Phương thức thanh toán không được để trống")
    private PaymentMethod paymentMethod;
}
