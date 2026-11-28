package com.smartcourt.repository;

import com.smartcourt.entity.Venue;
import com.smartcourt.enums.VenueStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VenueRepository extends JpaRepository<Venue, Long> {

    List<Venue> findByStatus(VenueStatus status);

    List<Venue> findByStatusAndCityIgnoreCase(VenueStatus status, String city);

    List<Venue> findByStatusAndCityIgnoreCaseAndDistrictIgnoreCase(VenueStatus status, String city, String district);
}
