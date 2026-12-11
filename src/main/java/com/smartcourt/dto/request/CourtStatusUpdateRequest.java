package com.smartcourt.dto.request;

import com.smartcourt.enums.CourtStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CourtStatusUpdateRequest {

    @NotNull(message = "Trạng thái sân không được để trống")
    private CourtStatus status;
}
