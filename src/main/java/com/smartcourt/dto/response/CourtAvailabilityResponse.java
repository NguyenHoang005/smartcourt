package com.smartcourt.dto.response;

import com.smartcourt.enums.CourtStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Getter
@Builder
public class CourtAvailabilityResponse {

    private Long courtId;
    private String courtName;
    private LocalDate date;
    private LocalTime openTime;
    private LocalTime closeTime;
    private boolean isClosed;
    private CourtStatus courtStatus;
    private List<TimeSlotResponse> slots;
}
