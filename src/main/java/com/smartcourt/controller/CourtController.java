package com.smartcourt.controller;

import com.smartcourt.dto.request.CourtCreateRequest;
import com.smartcourt.dto.request.CourtStatusUpdateRequest;
import com.smartcourt.dto.request.CourtUpdateRequest;
import com.smartcourt.dto.response.ApiResponse;
import com.smartcourt.dto.response.CourtAvailabilityResponse;
import com.smartcourt.dto.response.CourtResponse;
import com.smartcourt.enums.CourtType;
import com.smartcourt.service.CourtService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class CourtController {

    private final CourtService courtService;

    /** PUBLIC — Danh sách sân đang hoạt động (ACTIVE) của cơ sở. */
    @GetMapping("/api/venues/{venueId}/courts")
    public ResponseEntity<ApiResponse<List<CourtResponse>>> getActiveCourtsByVenue(
            @PathVariable Long venueId,
            @RequestParam(required = false) CourtType type) {
        return ResponseEntity.ok(ApiResponse.success(courtService.getActiveCourtsByVenue(venueId, type)));
    }

    /** PUBLIC — Xem chi tiết một sân. */
    @GetMapping("/api/courts/{id}")
    public ResponseEntity<ApiResponse<CourtResponse>> getCourtById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(courtService.getCourtById(id)));
    }

    /** PUBLIC — Xem lịch trống (khung 30 phút) của một sân theo ngày (yyyy-MM-dd). */
    @GetMapping("/api/courts/{courtId}/availability")
    public ResponseEntity<ApiResponse<CourtAvailabilityResponse>> getCourtAvailability(
            @PathVariable Long courtId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(ApiResponse.success(courtService.getCourtAvailability(courtId, date)));
    }

    /** ADMIN — Lấy tất cả sân (kể cả MAINTENANCE, INACTIVE) của cơ sở. */
    @GetMapping("/api/admin/venues/{venueId}/courts")
    public ResponseEntity<ApiResponse<List<CourtResponse>>> getAllCourtsByVenue(@PathVariable Long venueId) {
        return ResponseEntity.ok(ApiResponse.success(courtService.getAllCourtsByVenue(venueId)));
    }

    /** ADMIN — Tạo sân mới trong cơ sở. */
    @PostMapping("/api/admin/venues/{venueId}/courts")
    public ResponseEntity<ApiResponse<CourtResponse>> createCourt(
            @PathVariable Long venueId,
            @Valid @RequestBody CourtCreateRequest request) {
        CourtResponse response = courtService.createCourt(venueId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Tạo sân thành công", response));
    }

    /** ADMIN — Cập nhật thông tin sân. */
    @PutMapping("/api/admin/courts/{id}")
    public ResponseEntity<ApiResponse<CourtResponse>> updateCourt(
            @PathVariable Long id,
            @Valid @RequestBody CourtUpdateRequest request) {
        CourtResponse response = courtService.updateCourt(id, request);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật sân thành công", response));
    }

    /** ADMIN — Đổi trạng thái sân (ACTIVE / MAINTENANCE / INACTIVE), kèm cảnh báo nếu có booking CONFIRMED. */
    @PatchMapping("/api/admin/courts/{id}/status")
    public ResponseEntity<ApiResponse<CourtResponse>> updateCourtStatus(
            @PathVariable Long id,
            @Valid @RequestBody CourtStatusUpdateRequest request) {
        CourtService.StatusChangeResult result = courtService.updateCourtStatus(id, request.getStatus());

        String message = result.upcomingConfirmedCount() > 0
                ? "Cập nhật trạng thái sân thành công. Cảnh báo: Hiện có "
                    + result.upcomingConfirmedCount()
                    + " lịch đặt đã xác nhận (CONFIRMED) sắp tới trên sân này."
                : "Cập nhật trạng thái sân thành công";

        return ResponseEntity.ok(ApiResponse.success(message, result.court()));
    }
}
