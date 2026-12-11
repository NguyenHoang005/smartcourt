package com.smartcourt.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalTime;

@Getter
@Builder
public class TimeSlotResponse {

    private LocalTime startTime;
    private LocalTime endTime;
    private boolean available;
}
