package com.smartcourt.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BookingCancelRequest {

    @Size(max = 255, message = "Lý do hủy tối đa 255 ký tự")
    private String cancelReason;
}
