package com.smartcourt.dto.response;

import com.smartcourt.entity.Court;
import com.smartcourt.enums.CourtStatus;
import com.smartcourt.enums.CourtType;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class CourtResponse {

    private Long id;
    private Long venueId;
    private String venueName;
    private String name;
    private CourtType courtType;
    private String description;
    private BigDecimal pricePerHour;
    private Integer minDurationMinutes;
    private Integer maxDurationMinutes;
    private CourtStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static CourtResponse from(Court entity) {
        return CourtResponse.builder()
                .id(entity.getId())
                .venueId(entity.getVenue().getId())
                .venueName(entity.getVenue().getName())
                .name(entity.getName())
                .courtType(entity.getCourtType())
                .description(entity.getDescription())
                .pricePerHour(entity.getPricePerHour())
                .minDurationMinutes(entity.getMinDurationMinutes())
                .maxDurationMinutes(entity.getMaxDurationMinutes())
                .status(entity.getStatus())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
