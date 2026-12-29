package com.roamly.backend.service;

import com.roamly.backend.dto.ItineraryItemResponse;
import com.roamly.backend.repository.ItineraryItemRepository;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ItineraryCacheService {

    private final ItineraryItemRepository itineraryItemRepository;

    public ItineraryCacheService(
            ItineraryItemRepository itineraryItemRepository) {

        this.itineraryItemRepository = itineraryItemRepository;
    }

    @Cacheable(
            cacheNames = "itineraries",
            key = "#p0"
    )
    @Transactional(readOnly = true)
    public List<ItineraryItemResponse> getCachedItems(
            Long tripId) {

        return itineraryItemRepository
                .findByTripIdOrderByStartTimeAsc(tripId)
                .stream()
                .map(ItineraryItemResponse::from)
                .collect(Collectors.toCollection(ArrayList::new));
    }
}