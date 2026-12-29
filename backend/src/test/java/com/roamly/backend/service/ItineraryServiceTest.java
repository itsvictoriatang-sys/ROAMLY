package com.roamly.backend.service;

import com.roamly.backend.dto.*;
import com.roamly.backend.entity.*;
import com.roamly.backend.exception.*;
import com.roamly.backend.repository.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ItineraryServiceTest {

    @Mock
    private ItineraryItemRepository itineraryItemRepository;

    @Mock
    private TripRepository tripRepository;

    @Mock
    private TripMemberRepository tripMemberRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private ItineraryService itineraryService;

    private Trip trip;
    private ItineraryItem existingItem;

    private static final Long TRIP_ID = 1L;
    private static final Long ITEM_ID = 10L;

    private static final String EMAIL =
            "alice@example.com";

    private static final LocalDateTime START_TIME =
            LocalDateTime.of(2027, 1, 11, 10, 0);

    private static final LocalDateTime END_TIME =
            LocalDateTime.of(2027, 1, 11, 12, 0);

    @BeforeEach
    void setUp() {

        trip = Trip.builder()
                .id(TRIP_ID)
                .name("Seattle Trip")
                .destination("Seattle")
                .startDate(LocalDate.of(2027, 1, 10))
                .endDate(LocalDate.of(2027, 1, 15))
                .build();

        existingItem = ItineraryItem.builder()
                .id(ITEM_ID)
                .trip(trip)
                .title("Space Needle")
                .location("Seattle")
                .type(ItineraryItemType.ACTIVITY)
                .startTime(START_TIME)
                .endTime(END_TIME)
                .version(0L)
                .build();
    }

    // =========================
    // CREATE
    // =========================

    @Test
    void createItemSuccessfully() {

        mockAccess(TripRole.EDITOR);

        when(itineraryItemRepository.findByTripId(TRIP_ID))
                .thenReturn(List.of());

        mockSave();

        ItineraryItem result = itineraryService.createItem(
                TRIP_ID,
                createRequest(START_TIME, END_TIME),
                EMAIL
        );

        assertEquals("Space Needle", result.getTitle());
        assertEquals(START_TIME, result.getStartTime());
        assertEquals(END_TIME, result.getEndTime());

        verify(itineraryItemRepository)
                .saveAndFlush(any(ItineraryItem.class));

        verifyEvent(ItineraryEventType.CREATED);
    }

    @Test
    void rejectViewerCreatingItem() {

        mockAccess(TripRole.VIEWER);

        assertThrows(
                ForbiddenTripActionException.class,
                () -> itineraryService.createItem(
                        TRIP_ID,
                        createRequest(START_TIME, END_TIME),
                        EMAIL
                )
        );

        verifyNoInteractions(
                itineraryItemRepository,
                eventPublisher
        );
    }

    @Test
    void rejectNonMemberCreatingItem() {

        when(tripRepository.findById(TRIP_ID))
                .thenReturn(Optional.of(trip));

        when(tripMemberRepository
                .findByTripIdAndUserEmail(TRIP_ID, EMAIL))
                .thenReturn(Optional.empty());

        assertThrows(
                ForbiddenTripActionException.class,
                () -> itineraryService.createItem(
                        TRIP_ID,
                        createRequest(START_TIME, END_TIME),
                        EMAIL
                )
        );

        verifyNoInteractions(
                itineraryItemRepository,
                eventPublisher
        );
    }

    @Test
    void rejectInvalidTimeRange() {

        mockAccess(TripRole.OWNER);

        assertThrows(
                InvalidItineraryTimeException.class,
                () -> itineraryService.createItem(
                        TRIP_ID,
                        createRequest(END_TIME, START_TIME),
                        EMAIL
                )
        );

        verifyNoInteractions(
                itineraryItemRepository,
                eventPublisher
        );
    }

    @Test
    void rejectItemOutsideTripDates() {

        mockAccess(TripRole.OWNER);

        LocalDateTime outsideStart =
                LocalDateTime.of(2027, 1, 16, 10, 0);

        LocalDateTime outsideEnd =
                outsideStart.plusHours(2);

        assertThrows(
                ItineraryOutsideTripDatesException.class,
                () -> itineraryService.createItem(
                        TRIP_ID,
                        createRequest(outsideStart, outsideEnd),
                        EMAIL
                )
        );

        verifyNoInteractions(
                itineraryItemRepository,
                eventPublisher
        );
    }

    @Test
    void rejectOverlappingSchedule() {

        mockAccess(TripRole.OWNER);

        when(itineraryItemRepository.findByTripId(TRIP_ID))
                .thenReturn(List.of(existingItem));

        assertThrows(
                ItineraryConflictException.class,
                () -> itineraryService.createItem(
                        TRIP_ID,
                        createRequest(
                                START_TIME.plusHours(1),
                                END_TIME.plusHours(1)
                        ),
                        EMAIL
                )
        );

        verify(itineraryItemRepository, never())
                .saveAndFlush(any(ItineraryItem.class));

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void allowBackToBackSchedule() {

        mockAccess(TripRole.EDITOR);

        when(itineraryItemRepository.findByTripId(TRIP_ID))
                .thenReturn(List.of(existingItem));

        mockSave();

        ItineraryItem result = itineraryService.createItem(
                TRIP_ID,
                createRequest(
                        END_TIME,
                        END_TIME.plusHours(1)
                ),
                EMAIL
        );

        assertEquals(END_TIME, result.getStartTime());

        verify(itineraryItemRepository)
                .saveAndFlush(any(ItineraryItem.class));

        verifyEvent(ItineraryEventType.CREATED);
    }

    // =========================
    // UPDATE
    // =========================

    @Test
    void updateItemSuccessfully() {

        mockAccess(TripRole.EDITOR);

        when(itineraryItemRepository.findById(ITEM_ID))
                .thenReturn(Optional.of(existingItem));

        when(itineraryItemRepository.findByTripId(TRIP_ID))
                .thenReturn(List.of(existingItem));

        mockSave();

        UpdateItineraryItemRequest request =
                updateRequest(0L);

        ItineraryItem result = itineraryService.updateItem(
                TRIP_ID,
                ITEM_ID,
                request,
                EMAIL
        );

        assertEquals("Updated Space Needle", result.getTitle());
        assertEquals(ITEM_ID, result.getId());

        verify(itineraryItemRepository)
                .saveAndFlush(existingItem);

        verifyEvent(ItineraryEventType.UPDATED);
    }

    @Test
    void rejectStaleVersionUpdate() {

        mockAccess(TripRole.EDITOR);

        existingItem.setVersion(2L);

        when(itineraryItemRepository.findById(ITEM_ID))
                .thenReturn(Optional.of(existingItem));

        assertThrows(
                ConcurrentUpdateException.class,
                () -> itineraryService.updateItem(
                        TRIP_ID,
                        ITEM_ID,
                        updateRequest(1L),
                        EMAIL
                )
        );

        verify(itineraryItemRepository, never())
                .saveAndFlush(any(ItineraryItem.class));

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void rejectViewerUpdatingItem() {

        mockAccess(TripRole.VIEWER);

        assertThrows(
                ForbiddenTripActionException.class,
                () -> itineraryService.updateItem(
                        TRIP_ID,
                        ITEM_ID,
                        updateRequest(0L),
                        EMAIL
                )
        );

        verifyNoInteractions(
                itineraryItemRepository,
                eventPublisher
        );
    }

    // =========================
    // DELETE
    // =========================

    @Test
    void deleteItemSuccessfully() {

        mockAccess(TripRole.OWNER);

        when(itineraryItemRepository.findById(ITEM_ID))
                .thenReturn(Optional.of(existingItem));

        itineraryService.deleteItem(
                TRIP_ID,
                ITEM_ID,
                EMAIL
        );

        verify(itineraryItemRepository)
                .delete(existingItem);

        verifyEvent(ItineraryEventType.DELETED);
    }

    @Test
    void rejectDeletingItemFromAnotherTrip() {

        mockAccess(TripRole.OWNER);

        Trip anotherTrip = Trip.builder()
                .id(99L)
                .build();

        existingItem.setTrip(anotherTrip);

        when(itineraryItemRepository.findById(ITEM_ID))
                .thenReturn(Optional.of(existingItem));

        assertThrows(
                ItineraryItemNotFoundException.class,
                () -> itineraryService.deleteItem(
                        TRIP_ID,
                        ITEM_ID,
                        EMAIL
                )
        );

        verify(itineraryItemRepository, never())
                .delete(any(ItineraryItem.class));

        verifyNoInteractions(eventPublisher);
    }

    // =========================
    // TEST HELPERS
    // =========================

    private void mockAccess(TripRole role) {

        TripMember membership = TripMember.builder()
                .trip(trip)
                .role(role)
                .build();

        when(tripRepository.findById(TRIP_ID))
                .thenReturn(Optional.of(trip));

        when(tripMemberRepository
                .findByTripIdAndUserEmail(TRIP_ID, EMAIL))
                .thenReturn(Optional.of(membership));
    }

    private void mockSave() {

        when(itineraryItemRepository
                .saveAndFlush(any(ItineraryItem.class)))
                .thenAnswer(invocation -> {

                    ItineraryItem item =
                            invocation.getArgument(0);

                    if (item.getId() == null) {
                        item.setId(ITEM_ID);
                    }

                    return item;
                });
    }

    private CreateItineraryItemRequest createRequest(
            LocalDateTime startTime,
            LocalDateTime endTime) {

        CreateItineraryItemRequest request =
                new CreateItineraryItemRequest();

        request.setTitle("Space Needle");
        request.setLocation("Seattle");
        request.setType(ItineraryItemType.ACTIVITY);
        request.setStartTime(startTime);
        request.setEndTime(endTime);
        request.setNotes("Test itinerary");

        return request;
    }

    private UpdateItineraryItemRequest updateRequest(
            Long version) {

        UpdateItineraryItemRequest request =
                new UpdateItineraryItemRequest();

        request.setTitle("Updated Space Needle");
        request.setLocation("Seattle");
        request.setType(ItineraryItemType.ACTIVITY);
        request.setStartTime(START_TIME);
        request.setEndTime(END_TIME);
        request.setNotes("Updated itinerary");
        request.setVersion(version);

        return request;
    }

    private void verifyEvent(
            ItineraryEventType expectedType) {

        ArgumentCaptor<ItineraryEvent> captor =
                ArgumentCaptor.forClass(ItineraryEvent.class);

        verify(eventPublisher)
                .publishEvent(captor.capture());

        ItineraryEvent event = captor.getValue();

        assertEquals(expectedType, event.getEventType());
        assertEquals(TRIP_ID, event.getTripId());
        assertEquals(ITEM_ID, event.getItemId());
        assertEquals(EMAIL, event.getPerformedBy());

        if (expectedType == ItineraryEventType.DELETED) {
            assertNull(event.getItem());
        } else {
            assertNotNull(event.getItem());
        }
    }
}