package com.smartcourt.service;

import com.smartcourt.dto.request.VenueCreateRequest;
import com.smartcourt.dto.request.VenueUpdateRequest;
import com.smartcourt.dto.response.VenueResponse;
import com.smartcourt.entity.OperatingHours;
import com.smartcourt.entity.Venue;
import com.smartcourt.enums.VenueStatus;
import com.smartcourt.exception.ResourceNotFoundException;
import com.smartcourt.repository.OperatingHoursRepository;
import com.smartcourt.repository.VenueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
public class VenueService {

    private final VenueRepository venueRepository;
    private final OperatingHoursRepository operatingHoursRepository;

    /**
     * Tạo cơ sở mới + tự động tạo 7 dòng giờ mở cửa mặc định (05:00 - 23:00).
     */
    @Transactional
    public VenueResponse createVenue(VenueCreateRequest request) {
        Venue venue = Venue.builder()
                .name(request.getName())
                .city(request.getCity())
                .district(request.getDistrict())
                .address(request.getAddress())
                .description(request.getDescription())
                .build();

        venue = venueRepository.save(venue);

        Venue savedVenue = venue;
        List<OperatingHours> defaultHours = Arrays.stream(DayOfWeek.values())
                .map(day -> OperatingHours.builder()
                        .venue(savedVenue)
                        .dayOfWeek(day)
                        .openTime(LocalTime.of(5, 0))
                        .closeTime(LocalTime.of(23, 0))
                        .isClosed(false)
                        .build())
                .toList();

        operatingHoursRepository.saveAll(defaultHours);

        return VenueResponse.from(venue);
    }

    @Transactional
    public VenueResponse updateVenue(Long id, VenueUpdateRequest request) {
        Venue venue = venueRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy cơ sở với ID: " + id));

        venue.setName(request.getName());
        venue.setCity(request.getCity());
        venue.setDistrict(request.getDistrict());
        venue.setAddress(request.getAddress());
        venue.setDescription(request.getDescription());
        venue.setStatus(request.getStatus());

        return VenueResponse.from(venueRepository.save(venue));
    }

    public VenueResponse getVenueById(Long id) {
        Venue venue = venueRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy cơ sở với ID: " + id));
        return VenueResponse.from(venue);
    }

    public List<VenueResponse> getAllVenuesForAdmin() {
        return venueRepository.findAll().stream()
                .map(VenueResponse::from)
                .toList();
    }

    /**
     * Tìm cơ sở đang hoạt động (ACTIVE).
     * Có thể lọc theo thành phố và quận/huyện.
     */
    public List<VenueResponse> searchVenues(String city, String district) {
        List<Venue> venues;

        if (city != null && district != null) {
            venues = venueRepository.findByStatusAndCityIgnoreCaseAndDistrictIgnoreCase(
                    VenueStatus.ACTIVE, city, district);
        } else if (city != null) {
            venues = venueRepository.findByStatusAndCityIgnoreCase(VenueStatus.ACTIVE, city);
        } else {
            venues = venueRepository.findByStatus(VenueStatus.ACTIVE);
        }

        return venues.stream().map(VenueResponse::from).toList();
    }
}
