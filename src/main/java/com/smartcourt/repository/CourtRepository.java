package com.smartcourt.repository;

import com.smartcourt.entity.Court;
import com.smartcourt.enums.CourtStatus;
import com.smartcourt.enums.CourtType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourtRepository extends JpaRepository<Court, Long> {

    List<Court> findByVenueId(Long venueId);

    List<Court> findByVenueIdAndStatus(Long venueId, CourtStatus status);

    List<Court> findByVenueIdAndCourtTypeAndStatus(Long venueId, CourtType courtType, CourtStatus status);

    boolean existsByVenueIdAndNameIgnoreCase(Long venueId, String name);

    boolean existsByVenueIdAndNameIgnoreCaseAndIdNot(Long venueId, String name, Long id);
}
