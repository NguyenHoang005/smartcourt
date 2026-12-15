package com.smartcourt.dto.response;

import com.smartcourt.entity.Booking;
import com.smartcourt.enums.BookingStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class BookingResponse {

    private Long id;
    private String bookingCode;
    private Long userId;
    private String userName;
    private Long courtId;
    private String courtName;
    private Long venueId;
    private String venueName;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private BigDecimal totalPrice;
    private BookingStatus status;
    private LocalDateTime expiredAt;
    private String cancelReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static BookingResponse from(Booking entity) {
        return BookingResponse.builder()
                .id(entity.getId())
                .bookingCode(entity.getBookingCode())
                .userId(entity.getUser().getId())
                .userName(entity.getUser().getFullName())
                .courtId(entity.getCourt().getId())
                .courtName(entity.getCourt().getName())
                .venueId(entity.getCourt().getVenue().getId())
                .venueName(entity.getCourt().getVenue().getName())
                .startTime(entity.getStartTime())
                .endTime(entity.getEndTime())
                .totalPrice(entity.getTotalPrice())
                .status(entity.getStatus())
                .expiredAt(entity.getExpiredAt())
                .cancelReason(entity.getCancelReason())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
