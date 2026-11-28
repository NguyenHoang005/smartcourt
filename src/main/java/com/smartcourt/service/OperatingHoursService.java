package com.smartcourt.service;

import com.smartcourt.dto.request.OperatingHoursUpdateRequest;
import com.smartcourt.dto.response.OperatingHoursResponse;
import com.smartcourt.entity.OperatingHours;
import com.smartcourt.exception.BadRequestException;
import com.smartcourt.exception.ResourceNotFoundException;
import com.smartcourt.repository.OperatingHoursRepository;
import com.smartcourt.repository.VenueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OperatingHoursService {

    private final OperatingHoursRepository operatingHoursRepository;
    private final VenueRepository venueRepository;

    public List<OperatingHoursResponse> getOperatingHoursByVenueId(Long venueId) {
        if (!venueRepository.existsById(venueId)) {
            throw new ResourceNotFoundException("Không tìm thấy cơ sở với ID: " + venueId);
        }

        return operatingHoursRepository.findByVenueId(venueId).stream()
                .sorted(Comparator.comparing(oh -> oh.getDayOfWeek().getValue()))
                .map(OperatingHoursResponse::from)
                .toList();
    }

    @Transactional
    public OperatingHoursResponse updateOperatingHours(Long venueId, DayOfWeek dayOfWeek,
                                                       OperatingHoursUpdateRequest request) {
        if (!Boolean.TRUE.equals(request.getIsClosed())
                && !request.getOpenTime().isBefore(request.getCloseTime())) {
            throw new BadRequestException("Giờ mở cửa phải nhỏ hơn giờ đóng cửa");
        }

        OperatingHours operatingHours = operatingHoursRepository
                .findByVenueIdAndDayOfWeek(venueId, dayOfWeek)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy cấu hình giờ mở cửa cho cơ sở " + venueId + " ngày " + dayOfWeek));

        operatingHours.setOpenTime(request.getOpenTime());
        operatingHours.setCloseTime(request.getCloseTime());
        operatingHours.setIsClosed(request.getIsClosed());

        return OperatingHoursResponse.from(operatingHoursRepository.save(operatingHours));
    }
}
