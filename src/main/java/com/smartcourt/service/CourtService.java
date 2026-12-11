package com.smartcourt.service;

import com.smartcourt.dto.request.CourtCreateRequest;
import com.smartcourt.dto.request.CourtUpdateRequest;
import com.smartcourt.dto.response.CourtAvailabilityResponse;
import com.smartcourt.dto.response.CourtResponse;
import com.smartcourt.dto.response.TimeSlotResponse;
import com.smartcourt.entity.Booking;
import com.smartcourt.entity.Court;
import com.smartcourt.entity.OperatingHours;
import com.smartcourt.entity.Venue;
import com.smartcourt.enums.BookingStatus;
import com.smartcourt.enums.CourtStatus;
import com.smartcourt.enums.CourtType;
import com.smartcourt.enums.VenueStatus;
import com.smartcourt.exception.BadRequestException;
import com.smartcourt.exception.ConflictException;
import com.smartcourt.exception.ResourceNotFoundException;
import com.smartcourt.repository.BookingRepository;
import com.smartcourt.repository.CourtRepository;
import com.smartcourt.repository.OperatingHoursRepository;
import com.smartcourt.repository.VenueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CourtService {

    private static final int SLOT_STEP_MINUTES = 30;
    private static final int MIN_ADVANCE_MINUTES = 30;

    private final CourtRepository courtRepository;
    private final VenueRepository venueRepository;
    private final BookingRepository bookingRepository;
    private final OperatingHoursRepository operatingHoursRepository;

    /** PUBLIC — Lấy danh sách sân ACTIVE của một cơ sở (lọc theo loại sân nếu có). */
    @Transactional(readOnly = true)
    public List<CourtResponse> getActiveCourtsByVenue(Long venueId, CourtType type) {
        ensureVenueExists(venueId);

        List<Court> courts = (type != null)
                ? courtRepository.findByVenueIdAndCourtTypeAndStatus(venueId, type, CourtStatus.ACTIVE)
                : courtRepository.findByVenueIdAndStatus(venueId, CourtStatus.ACTIVE);

        return courts.stream().map(CourtResponse::from).toList();
    }

    /** PUBLIC — Xem chi tiết một sân. */
    @Transactional(readOnly = true)
    public CourtResponse getCourtById(Long id) {
        return CourtResponse.from(findCourtById(id));
    }

    /** ADMIN — Lấy toàn bộ sân (bao gồm MAINTENANCE, INACTIVE) của một cơ sở. */
    @Transactional(readOnly = true)
    public List<CourtResponse> getAllCourtsByVenue(Long venueId) {
        ensureVenueExists(venueId);
        return courtRepository.findByVenueId(venueId).stream()
                .map(CourtResponse::from)
                .toList();
    }

    @Transactional
    public CourtResponse createCourt(Long venueId, CourtCreateRequest request) {
        Venue venue = venueRepository.findById(venueId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy cơ sở với ID: " + venueId));

        String trimmedName = request.getName().trim();
        if (courtRepository.existsByVenueIdAndNameIgnoreCase(venueId, trimmedName)) {
            throw new ConflictException("Tên sân '" + trimmedName + "' đã tồn tại trong cơ sở này");
        }

        int minDuration = request.getMinDurationMinutes() != null ? request.getMinDurationMinutes() : 60;
        int maxDuration = request.getMaxDurationMinutes() != null ? request.getMaxDurationMinutes() : 180;
        validateDurations(minDuration, maxDuration);

        Court court = Court.builder()
                .venue(venue)
                .name(trimmedName)
                .courtType(request.getCourtType())
                .description(request.getDescription())
                .pricePerHour(request.getPricePerHour())
                .minDurationMinutes(minDuration)
                .maxDurationMinutes(maxDuration)
                .build();

        return CourtResponse.from(courtRepository.save(court));
    }

    @Transactional
    public CourtResponse updateCourt(Long id, CourtUpdateRequest request) {
        Court court = findCourtById(id);

        String trimmedName = request.getName().trim();
        if (courtRepository.existsByVenueIdAndNameIgnoreCaseAndIdNot(court.getVenue().getId(), trimmedName, id)) {
            throw new ConflictException("Tên sân '" + trimmedName + "' đã tồn tại trong cơ sở này");
        }

        int minDuration = request.getMinDurationMinutes() != null
                ? request.getMinDurationMinutes()
                : court.getMinDurationMinutes();
        int maxDuration = request.getMaxDurationMinutes() != null
                ? request.getMaxDurationMinutes()
                : court.getMaxDurationMinutes();
        validateDurations(minDuration, maxDuration);

        court.setName(trimmedName);
        court.setCourtType(request.getCourtType());
        court.setDescription(request.getDescription());
        court.setPricePerHour(request.getPricePerHour());
        court.setMinDurationMinutes(minDuration);
        court.setMaxDurationMinutes(maxDuration);

        return CourtResponse.from(courtRepository.save(court));
    }

    /**
     * Đổi trạng thái sân (ACTIVE / MAINTENANCE / INACTIVE).
     * Khi tắt sân (MAINTENANCE / INACTIVE), trả về số booking CONFIRMED sắp tới để cảnh báo Admin.
     */
    @Transactional
    public StatusChangeResult updateCourtStatus(Long id, CourtStatus newStatus) {
        Court court = findCourtById(id);
        court.setStatus(newStatus);
        Court saved = courtRepository.save(court);

        long upcomingConfirmed = 0;
        if (newStatus != CourtStatus.ACTIVE) {
            upcomingConfirmed = bookingRepository.countByCourtIdAndStatusAndStartTimeAfter(
                    id, BookingStatus.CONFIRMED, LocalDateTime.now());
        }

        return new StatusChangeResult(CourtResponse.from(saved), upcomingConfirmed);
    }

    /** PUBLIC — Xem các khung giờ trống (bước 30 phút) của một sân trong ngày. */
    @Transactional(readOnly = true)
    public CourtAvailabilityResponse getCourtAvailability(Long courtId, LocalDate date) {
        LocalDate today = LocalDate.now();
        if (date.isBefore(today)) {
            throw new BadRequestException("Không thể xem lịch trống của ngày trong quá khứ");
        }

        Court court = findCourtById(courtId);
        Venue venue = court.getVenue();

        OperatingHours operatingHours = operatingHoursRepository
                .findByVenueIdAndDayOfWeek(venue.getId(), date.getDayOfWeek())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy cấu hình giờ mở cửa cho cơ sở " + venue.getId() + " ngày " + date.getDayOfWeek()));

        boolean closed = Boolean.TRUE.equals(operatingHours.getIsClosed())
                || venue.getStatus() != VenueStatus.ACTIVE
                || court.getStatus() != CourtStatus.ACTIVE;

        if (closed) {
            return CourtAvailabilityResponse.builder()
                    .courtId(court.getId())
                    .courtName(court.getName())
                    .date(date)
                    .openTime(operatingHours.getOpenTime())
                    .closeTime(operatingHours.getCloseTime())
                    .isClosed(true)
                    .courtStatus(court.getStatus())
                    .slots(List.of())
                    .build();
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime minBookingStart = now.plusMinutes(MIN_ADVANCE_MINUTES);
        LocalDateTime rangeStart = date.atTime(operatingHours.getOpenTime());
        LocalDateTime rangeEnd = date.atTime(operatingHours.getCloseTime());

        List<Booking> activeBookings = bookingRepository.findActiveBookingsInRange(
                courtId, rangeStart, rangeEnd, now);

        List<TimeSlotResponse> slots = new ArrayList<>();
        LocalTime cursor = operatingHours.getOpenTime();
        LocalTime closeTime = operatingHours.getCloseTime();

        while (!cursor.plusMinutes(SLOT_STEP_MINUTES).isAfter(closeTime)) {
            LocalTime slotEnd = cursor.plusMinutes(SLOT_STEP_MINUTES);
            LocalDateTime slotStartDt = date.atTime(cursor);
            LocalDateTime slotEndDt = date.atTime(slotEnd);

            boolean booked = activeBookings.stream().anyMatch(
                    b -> b.getStartTime().isBefore(slotEndDt) && b.getEndTime().isAfter(slotStartDt));
            boolean tooSoon = slotStartDt.isBefore(minBookingStart);

            slots.add(TimeSlotResponse.builder()
                    .startTime(cursor)
                    .endTime(slotEnd)
                    .available(!booked && !tooSoon)
                    .build());

            cursor = slotEnd;
        }

        return CourtAvailabilityResponse.builder()
                .courtId(court.getId())
                .courtName(court.getName())
                .date(date)
                .openTime(operatingHours.getOpenTime())
                .closeTime(operatingHours.getCloseTime())
                .isClosed(false)
                .courtStatus(court.getStatus())
                .slots(slots)
                .build();
    }

    public record StatusChangeResult(CourtResponse court, long upcomingConfirmedCount) {}

    private Court findCourtById(Long id) {
        return courtRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sân với ID: " + id));
    }

    private void ensureVenueExists(Long venueId) {
        if (!venueRepository.existsById(venueId)) {
            throw new ResourceNotFoundException("Không tìm thấy cơ sở với ID: " + venueId);
        }
    }

    private void validateDurations(int minDuration, int maxDuration) {
        if (minDuration < 30 || minDuration % 30 != 0 || maxDuration % 30 != 0) {
            throw new BadRequestException("Thời lượng đặt tối thiểu và tối đa phải là bội số của 30 phút (tối thiểu 30 phút)");
        }
        if (minDuration > maxDuration) {
            throw new BadRequestException("Thời lượng tối thiểu không được lớn hơn thời lượng tối đa");
        }
    }
}
