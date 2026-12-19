package com.smartcourt.controller;

import com.smartcourt.dto.request.VenueCreateRequest;
import com.smartcourt.dto.request.VenueUpdateRequest;
import com.smartcourt.dto.response.ApiResponse;
import com.smartcourt.dto.response.VenueResponse;
import com.smartcourt.service.VenueService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class VenueController {

    private final VenueService venueService;

    /** PUBLIC — Tìm cơ sở theo thành phố, quận/huyện (chỉ trả về ACTIVE). */
    @GetMapping("/api/venues")
    public ResponseEntity<ApiResponse<List<VenueResponse>>> searchVenues(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String district) {
        return ResponseEntity.ok(ApiResponse.success(venueService.searchVenues(city, district)));
    }

    /** PUBLIC — Xem chi tiết cơ sở. */
    @GetMapping("/api/venues/{id}")
    public ResponseEntity<ApiResponse<VenueResponse>> getVenueById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(venueService.getVenueById(id)));
    }

    /** ADMIN — Lấy toàn bộ cơ sở (bao gồm ACTIVE và INACTIVE). */
    @GetMapping("/api/admin/venues")
    public ResponseEntity<ApiResponse<List<VenueResponse>>> getAllVenuesForAdmin() {
        return ResponseEntity.ok(ApiResponse.success(venueService.getAllVenuesForAdmin()));
    }

    /** ADMIN — Tạo cơ sở mới (tự động tạo 7 dòng giờ mở cửa mặc định). */
    @PostMapping("/api/admin/venues")
    public ResponseEntity<ApiResponse<VenueResponse>> createVenue(
            @Valid @RequestBody VenueCreateRequest request) {
        VenueResponse response = venueService.createVenue(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Tạo cơ sở thành công", response));
    }

    /** ADMIN — Cập nhật thông tin cơ sở (bao gồm đổi trạng thái ACTIVE/INACTIVE). */
    @PutMapping("/api/admin/venues/{id}")
    public ResponseEntity<ApiResponse<VenueResponse>> updateVenue(
            @PathVariable Long id,
            @Valid @RequestBody VenueUpdateRequest request) {
        VenueResponse response = venueService.updateVenue(id, request);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật cơ sở thành công", response));
    }
}
