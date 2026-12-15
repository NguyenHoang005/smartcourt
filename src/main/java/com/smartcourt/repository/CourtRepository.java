package com.smartcourt.repository;

import com.smartcourt.entity.Court;
import com.smartcourt.enums.CourtStatus;
import com.smartcourt.enums.CourtType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CourtRepository extends JpaRepository<Court, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Court c WHERE c.id = :id")
    Optional<Court> findByIdWithLock(@Param("id") Long id);

    List<Court> findByVenueId(Long venueId);

    List<Court> findByVenueIdAndStatus(Long venueId, CourtStatus status);

    List<Court> findByVenueIdAndCourtTypeAndStatus(Long venueId, CourtType courtType, CourtStatus status);

    boolean existsByVenueIdAndNameIgnoreCase(Long venueId, String name);

    boolean existsByVenueIdAndNameIgnoreCaseAndIdNot(Long venueId, String name, Long id);
}
