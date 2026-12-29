package com.roamly.backend.repository;

import com.roamly.backend.entity.ItineraryItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ItineraryItemRepository
        extends JpaRepository<ItineraryItem, Long> {

    List<ItineraryItem> findByTripIdOrderByStartTimeAsc(Long tripId);

    List<ItineraryItem> findByTripId(Long tripId);
}