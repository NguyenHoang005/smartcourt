package com.smartcourt.dto.response;

import com.smartcourt.entity.OperatingHours;
import lombok.Builder;
import lombok.Getter;

import java.time.DayOfWeek;
import java.time.LocalTime;

@Getter
@Builder
public class OperatingHoursResponse {

    private Long id;
    private Long venueId;
    private DayOfWeek dayOfWeek;
    private LocalTime openTime;
    private LocalTime closeTime;
    private Boolean isClosed;

    public static OperatingHoursResponse from(OperatingHours entity) {
        return OperatingHoursResponse.builder()
                .id(entity.getId())
                .venueId(entity.getVenue().getId())
                .dayOfWeek(entity.getDayOfWeek())
                .openTime(entity.getOpenTime())
                .closeTime(entity.getCloseTime())
                .isClosed(entity.getIsClosed())
                .build();
    }
}
