package com.smartcourt.dto.request;

import com.smartcourt.enums.CourtType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class CourtUpdateRequest {

    @NotBlank(message = "Tên sân không được để trống")
    @Size(max = 100, message = "Tên sân tối đa 100 ký tự")
    private String name;

    @NotNull(message = "Loại sân không được để trống")
    private CourtType courtType;

    private String description;

    @NotNull(message = "Giá thuê theo giờ không được để trống")
    @DecimalMin(value = "0.0", inclusive = false, message = "Giá thuê theo giờ phải lớn hơn 0")
    private BigDecimal pricePerHour;

    private Integer minDurationMinutes;

    private Integer maxDurationMinutes;
}
