package com.smartcourt.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MockPaymentCallbackRequest {

    @NotBlank(message = "Mã giao dịch không được để trống")
    private String transactionId;

    @NotNull(message = "Kết quả thanh toán không được để trống")
    private Boolean success;

    private String rawCallbackData;
}
