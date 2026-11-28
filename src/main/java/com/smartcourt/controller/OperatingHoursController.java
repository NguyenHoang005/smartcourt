package com.smartcourt.controller;

import com.smartcourt.dto.request.OperatingHoursUpdateRequest;
import com.smartcourt.dto.response.ApiResponse;
import com.smartcourt.dto.response.OperatingHoursResponse;
import com.smartcourt.service.OperatingHoursService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.DayOfWeek;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class OperatingHoursController {

    private final OperatingHoursService operatingHoursService;

    /** PUBLIC — Xem giờ mở cửa của một cơ sở. */
    @GetMapping("/api/venues/{venueId}/operating-hours")
    public ResponseEntity<ApiResponse<List<OperatingHoursResponse>>> getOperatingHours(
            @PathVariable Long venueId) {
        return ResponseEntity.ok(ApiResponse.success(
                operatingHoursService.getOperatingHoursByVenueId(venueId)));
    }

    /** ADMIN — Cập nhật giờ mở cửa của một cơ sở theo ngày trong tuần. */
    @PutMapping("/api/admin/venues/{venueId}/operating-hours/{dayOfWeek}")
    public ResponseEntity<ApiResponse<OperatingHoursResponse>> updateOperatingHours(
            @PathVariable Long venueId,
            @PathVariable DayOfWeek dayOfWeek,
            @Valid @RequestBody OperatingHoursUpdateRequest request) {
        OperatingHoursResponse response = operatingHoursService.updateOperatingHours(
                venueId, dayOfWeek, request);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật giờ mở cửa thành công", response));
    }
}
