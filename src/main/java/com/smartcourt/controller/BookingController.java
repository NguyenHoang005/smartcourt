package com.smartcourt.controller;

import com.smartcourt.dto.request.BookingCancelRequest;
import com.smartcourt.dto.request.BookingCreateRequest;
import com.smartcourt.dto.response.ApiResponse;
import com.smartcourt.dto.response.BookingResponse;
import com.smartcourt.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    /** USER/ADMIN — Đặt sân (tạo booking PENDING_PAYMENT giữ chỗ 5 phút). */
    @PostMapping("/api/bookings")
    public ResponseEntity<ApiResponse<BookingResponse>> createBooking(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody BookingCreateRequest request) {
        BookingResponse response = bookingService.createBooking(userDetails.getUsername(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Giữ chỗ thành công, vui lòng thanh toán trong 5 phút", response));
    }

    /** USER/ADMIN — Xem lịch sử đặt sân của chính mình. */
    @GetMapping("/api/bookings/my")
    public ResponseEntity<ApiResponse<List<BookingResponse>>> getMyBookings(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success(
                bookingService.getMyBookings(userDetails.getUsername())));
    }

    /** USER/ADMIN — Xem chi tiết booking theo mã. */
    @GetMapping("/api/bookings/{bookingCode}")
    public ResponseEntity<ApiResponse<BookingResponse>> getBookingByCode(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String bookingCode) {
        return ResponseEntity.ok(ApiResponse.success(
                bookingService.getBookingByCode(userDetails.getUsername(), bookingCode)));
    }

    /** USER/ADMIN — Hủy đơn đặt sân của mình. */
    @PatchMapping("/api/bookings/{id}/cancel")
    public ResponseEntity<ApiResponse<BookingResponse>> cancelBooking(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id,
            @Valid @RequestBody(required = false) BookingCancelRequest request) {
        BookingResponse response = bookingService.cancelBooking(userDetails.getUsername(), id, request);
        return ResponseEntity.ok(ApiResponse.success("Hủy đơn đặt sân thành công", response));
    }

    /** ADMIN — Xem toàn bộ đơn đặt sân trong hệ thống. */
    @GetMapping("/api/admin/bookings")
    public ResponseEntity<ApiResponse<List<BookingResponse>>> getAllBookingsForAdmin() {
        return ResponseEntity.ok(ApiResponse.success(bookingService.getAllBookingsForAdmin()));
    }
}
