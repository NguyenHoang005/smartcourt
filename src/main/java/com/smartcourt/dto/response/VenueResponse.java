package com.smartcourt.dto.response;

import com.smartcourt.entity.Venue;
import com.smartcourt.enums.VenueStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class VenueResponse {

    private Long id;
    private String name;
    private String city;
    private String district;
    private String address;
    private String description;
    private VenueStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static VenueResponse from(Venue entity) {
        return VenueResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .city(entity.getCity())
                .district(entity.getDistrict())
                .address(entity.getAddress())
                .description(entity.getDescription())
                .status(entity.getStatus())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
