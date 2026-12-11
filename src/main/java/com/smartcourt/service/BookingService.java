package com.smartcourt.service;

import com.smartcourt.dto.request.BookingCancelRequest;
import com.smartcourt.dto.request.BookingCreateRequest;
import com.smartcourt.dto.response.BookingResponse;
import com.smartcourt.entity.Booking;
import com.smartcourt.entity.Court;
import com.smartcourt.entity.OperatingHours;
import com.smartcourt.entity.User;
import com.smartcourt.entity.Venue;
import com.smartcourt.enums.BookingStatus;
import com.smartcourt.enums.CourtStatus;
import com.smartcourt.enums.UserRole;
import com.smartcourt.enums.VenueStatus;
import com.smartcourt.exception.BadRequestException;
import com.smartcourt.exception.ConflictException;
import com.smartcourt.exception.ResourceNotFoundException;
import com.smartcourt.repository.BookingRepository;
import com.smartcourt.repository.CourtRepository;
import com.smartcourt.repository.OperatingHoursRepository;
import com.smartcourt.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BookingService {

    private static final int HOLD_MINUTES = 5;
    private static final int MIN_ADVANCE_MINUTES = 30;
    private static final int CANCEL_DEADLINE_HOURS = 2;

    private final BookingRepository bookingRepository;
    private final CourtRepository courtRepository;
    private final UserRepository userRepository;
    private final OperatingHoursRepository operatingHoursRepository;

    /**
     * Tạo booking mới với Pessimistic Lock trên dòng Court để chống đặt trùng giờ đồng thời.
     * Trạng thái ban đầu: PENDING_PAYMENT (giữ chỗ 5 phút).
     */
    @Transactional
    public BookingResponse createBooking(String userEmail, BookingCreateRequest request) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng"));

        // Khóa dòng Court (SELECT ... FOR UPDATE) để tuần tự hóa các request đặt cùng 1 sân
        Court court = courtRepository.findByIdWithLock(request.getCourtId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sân với ID: " + request.getCourtId()));

        Venue venue = court.getVenue();
        if (venue.getStatus() != VenueStatus.ACTIVE) {
            throw new BadRequestException("Cơ sở này hiện đang tạm ngưng hoạt động");
        }
        if (court.getStatus() != CourtStatus.ACTIVE) {
            throw new BadRequestException("Sân này hiện không khả dụng để đặt");
        }

        LocalDateTime startTime = request.getStartTime();
        LocalDateTime endTime = request.getEndTime();
        LocalDateTime now = LocalDateTime.now();

        validateBookingTime(court, venue, startTime, endTime, now);

        List<Booking> conflicts = bookingRepository.findActiveBookingsInRange(
                court.getId(), startTime, endTime, now);
        if (!conflicts.isEmpty()) {
            throw new ConflictException("Khung giờ này đã có người đặt hoặc đang được giữ chỗ");
        }

        long durationMinutes = Duration.between(startTime, endTime).toMinutes();
        BigDecimal totalPrice = court.getPricePerHour()
                .multiply(BigDecimal.valueOf(durationMinutes))
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);

        Booking booking = Booking.builder()
                .bookingCode("SC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .user(user)
                .court(court)
                .startTime(startTime)
                .endTime(endTime)
                .totalPrice(totalPrice)
                .status(BookingStatus.PENDING_PAYMENT)
                .expiredAt(now.plusMinutes(HOLD_MINUTES))
                .build();

        return BookingResponse.from(bookingRepository.save(booking));
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getMyBookings(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng"));

        return bookingRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(BookingResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public BookingResponse getBookingByCode(String userEmail, String bookingCode) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng"));

        Booking booking = bookingRepository.findByBookingCode(bookingCode)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn đặt sân với mã: " + bookingCode));

        if (!booking.getUser().getId().equals(user.getId()) && user.getRole() != UserRole.ADMIN) {
            throw new BadRequestException("Bạn không có quyền xem đơn đặt sân này");
        }

        return BookingResponse.from(booking);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getAllBookingsForAdmin() {
        return bookingRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(BookingResponse::from)
                .toList();
    }

    @Transactional
    public BookingResponse cancelBooking(String userEmail, Long bookingId, BookingCancelRequest request) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn đặt sân với ID: " + bookingId));

        if (!booking.getUser().getEmail().equals(userEmail)) {
            throw new BadRequestException("Bạn không có quyền hủy đơn đặt sân này");
        }

        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT
                && booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BadRequestException("Chỉ có thể hủy đơn đang chờ thanh toán hoặc đã xác nhận");
        }

        if (booking.getStatus() == BookingStatus.CONFIRMED
                && LocalDateTime.now().isAfter(booking.getStartTime().minusHours(CANCEL_DEADLINE_HOURS))) {
            throw new BadRequestException("Chỉ được hủy lịch đã xác nhận trước giờ chơi ít nhất " + CANCEL_DEADLINE_HOURS + " tiếng");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setExpiredAt(null);
        if (request != null && request.getCancelReason() != null && !request.getCancelReason().isBlank()) {
            booking.setCancelReason(request.getCancelReason().trim());
        }

        return BookingResponse.from(bookingRepository.save(booking));
    }

    private void validateBookingTime(Court court, Venue venue,
                                     LocalDateTime startTime, LocalDateTime endTime, LocalDateTime now) {
        if (!startTime.isBefore(endTime)) {
            throw new BadRequestException("Thời gian bắt đầu phải nhỏ hơn thời gian kết thúc");
        }
        if (!startTime.toLocalDate().equals(endTime.toLocalDate())) {
            throw new BadRequestException("Thời gian đặt sân phải nằm trong cùng một ngày");
        }
        if (!isHalfHourStep(startTime) || !isHalfHourStep(endTime)) {
            throw new BadRequestException("Giờ bắt đầu và kết thúc phải làm tròn đến :00 hoặc :30");
        }
        if (startTime.isBefore(now.plusMinutes(MIN_ADVANCE_MINUTES))) {
            throw new BadRequestException("Phải đặt sân trước giờ chơi ít nhất " + MIN_ADVANCE_MINUTES + " phút");
        }

        long durationMinutes = Duration.between(startTime, endTime).toMinutes();
        if (durationMinutes < court.getMinDurationMinutes() || durationMinutes > court.getMaxDurationMinutes()) {
            throw new BadRequestException(String.format(
                    "Thời lượng đặt sân này phải từ %d đến %d phút",
                    court.getMinDurationMinutes(), court.getMaxDurationMinutes()));
        }

        OperatingHours operatingHours = operatingHoursRepository
                .findByVenueIdAndDayOfWeek(venue.getId(), startTime.getDayOfWeek())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giờ hoạt động của cơ sở"));

        if (Boolean.TRUE.equals(operatingHours.getIsClosed())) {
            throw new BadRequestException("Cơ sở đóng cửa vào ngày " + startTime.getDayOfWeek());
        }
        if (startTime.toLocalTime().isBefore(operatingHours.getOpenTime())
                || endTime.toLocalTime().isAfter(operatingHours.getCloseTime())) {
            throw new BadRequestException(String.format(
                    "Giờ đặt sân phải nằm trong khung giờ mở cửa (%s - %s)",
                    operatingHours.getOpenTime(), operatingHours.getCloseTime()));
        }
    }

    private boolean isHalfHourStep(LocalDateTime time) {
        return time.getMinute() % 30 == 0 && time.getSecond() == 0 && time.getNano() == 0;
    }
}
