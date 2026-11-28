package com.smartcourt.repository;

import com.smartcourt.entity.OperatingHours;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;

public interface OperatingHoursRepository extends JpaRepository<OperatingHours, Long> {

    List<OperatingHours> findByVenueId(Long venueId);

    Optional<OperatingHours> findByVenueIdAndDayOfWeek(Long venueId, DayOfWeek dayOfWeek);
}
