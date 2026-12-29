package com.roamly.backend.service;

import com.roamly.backend.dto.ItineraryItemResponse;
import com.roamly.backend.exception.ForbiddenTripActionException;
import com.roamly.backend.exception.TripNotFoundException;
import com.roamly.backend.repository.TripRepository;
import com.roamly.backend.repository.TripMemberRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ItineraryQueryServiceTest {

    @Mock
    private TripRepository tripRepository;

    @Mock
    private TripMemberRepository tripMemberRepository;

    @Mock
    private ItineraryCacheService itineraryCacheService;

    @InjectMocks
    private ItineraryQueryService itineraryQueryService;

    private static final Long TRIP_ID = 1L;

    private static final String EMAIL =
            "alice@example.com";

    @Test
    void getItemsSuccessfully() {

        when(tripRepository.existsById(TRIP_ID))
                .thenReturn(true);

        when(tripMemberRepository
                .existsByTripIdAndUserEmail(TRIP_ID, EMAIL))
                .thenReturn(true);

        ItineraryItemResponse item =
                ItineraryItemResponse.builder()
                        .id(10L)
                        .tripId(TRIP_ID)
                        .title("Space Needle")
                        .build();

        when(itineraryCacheService.getCachedItems(TRIP_ID))
                .thenReturn(List.of(item));

        List<ItineraryItemResponse> result =
                itineraryQueryService.getItems(
                        TRIP_ID,
                        EMAIL
                );

        assertEquals(1, result.size());
        assertEquals("Space Needle", result.get(0).getTitle());

        verify(itineraryCacheService)
                .getCachedItems(TRIP_ID);
    }

    @Test
    void rejectUnknownTrip() {

        when(tripRepository.existsById(TRIP_ID))
                .thenReturn(false);

        assertThrows(
                TripNotFoundException.class,
                () -> itineraryQueryService.getItems(
                        TRIP_ID,
                        EMAIL
                )
        );

        verifyNoInteractions(
                tripMemberRepository,
                itineraryCacheService
        );
    }

    @Test
    void rejectUnauthorizedCacheAccess() {

        when(tripRepository.existsById(TRIP_ID))
                .thenReturn(true);

        when(tripMemberRepository
                .existsByTripIdAndUserEmail(TRIP_ID, EMAIL))
                .thenReturn(false);

        assertThrows(
                ForbiddenTripActionException.class,
                () -> itineraryQueryService.getItems(
                        TRIP_ID,
                        EMAIL
                )
        );

        verifyNoInteractions(itineraryCacheService);
    }
}