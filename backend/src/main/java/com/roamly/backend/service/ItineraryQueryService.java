package com.roamly.backend.service;

import com.roamly.backend.dto.ItineraryItemResponse;
import com.roamly.backend.exception.ForbiddenTripActionException;
import com.roamly.backend.exception.TripNotFoundException;
import com.roamly.backend.repository.TripMemberRepository;
import com.roamly.backend.repository.TripRepository;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ItineraryQueryService {

    private final TripRepository tripRepository;
    private final TripMemberRepository tripMemberRepository;
    private final ItineraryCacheService itineraryCacheService;

    public ItineraryQueryService(
            TripRepository tripRepository,
            TripMemberRepository tripMemberRepository,
            ItineraryCacheService itineraryCacheService) {

        this.tripRepository = tripRepository;
        this.tripMemberRepository = tripMemberRepository;
        this.itineraryCacheService = itineraryCacheService;
    }

    public List<ItineraryItemResponse> getItems(
            Long tripId,
            String requesterEmail) {

        if (!tripRepository.existsById(tripId)) {

            throw new TripNotFoundException(
                    "Trip not found");
        }

        boolean isMember =
                tripMemberRepository
                        .existsByTripIdAndUserEmail(
                                tripId,
                                requesterEmail);

        if (!isMember) {

            throw new ForbiddenTripActionException(
                    "You do not have access to this trip");
        }

        return itineraryCacheService.getCachedItems(tripId);
    }
}