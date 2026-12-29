package com.roamly.backend.service;

import com.roamly.backend.dto.CreateItineraryItemRequest;
import com.roamly.backend.dto.UpdateItineraryItemRequest;
import com.roamly.backend.dto.ItineraryItemResponse;
import com.roamly.backend.dto.ItineraryEvent;
import com.roamly.backend.entity.ItineraryItem;
import com.roamly.backend.entity.ItineraryEventType;
import com.roamly.backend.entity.Trip;
import com.roamly.backend.entity.TripMember;
import com.roamly.backend.entity.TripRole;
import com.roamly.backend.exception.ConcurrentUpdateException;
import com.roamly.backend.exception.ForbiddenTripActionException;
import com.roamly.backend.exception.InvalidItineraryTimeException;
import com.roamly.backend.exception.ItineraryConflictException;
import com.roamly.backend.exception.ItineraryItemNotFoundException;
import com.roamly.backend.exception.ItineraryOutsideTripDatesException;
import com.roamly.backend.exception.TripNotFoundException;
import com.roamly.backend.repository.ItineraryItemRepository;
import com.roamly.backend.repository.TripMemberRepository;
import com.roamly.backend.repository.TripRepository;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class ItineraryService {

    private final ItineraryItemRepository itineraryItemRepository;
    private final TripRepository tripRepository;
    private final TripMemberRepository tripMemberRepository;
    private final ApplicationEventPublisher eventPublisher;

    public ItineraryService(
            ItineraryItemRepository itineraryItemRepository,
            TripRepository tripRepository,
            TripMemberRepository tripMemberRepository,
            ApplicationEventPublisher eventPublisher) {

        this.itineraryItemRepository = itineraryItemRepository;
        this.tripRepository = tripRepository;
        this.tripMemberRepository = tripMemberRepository;
        this.eventPublisher = eventPublisher;
    }

    // =========================
    // CREATE
    // =========================

    @Transactional
    public ItineraryItem createItem(
            Long tripId,
            CreateItineraryItemRequest request,
            String requesterEmail) {

        Trip trip = requireTrip(tripId);

        TripMember membership =
                requireMembership(tripId, requesterEmail);

        requireWritePermission(membership);

        validateTimeRange(
                request.getStartTime(),
                request.getEndTime());

        validateWithinTripDates(
                trip,
                request.getStartTime(),
                request.getEndTime());

        validateNoScheduleConflict(
                tripId,
                request.getStartTime(),
                request.getEndTime(),
                null);

        ItineraryItem item = ItineraryItem.builder()
                .trip(trip)
                .title(request.getTitle())
                .location(request.getLocation())
                .type(request.getType())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .notes(request.getNotes())
                .build();

        ItineraryItem savedItem =
                itineraryItemRepository.saveAndFlush(item);

        publishItineraryEvent(
                ItineraryEventType.CREATED,
                tripId,
                savedItem.getId(),
                requesterEmail,
                savedItem);

        return savedItem;
    }

    // =========================
    // READ
    // =========================

    @Transactional(readOnly = true)
    public List<ItineraryItem> getItems(
            Long tripId,
            String requesterEmail) {

        requireTrip(tripId);

        requireMembership(tripId, requesterEmail);

        return itineraryItemRepository
                .findByTripIdOrderByStartTimeAsc(tripId);
    }

    // =========================
    // UPDATE
    // =========================

    @Transactional
    public ItineraryItem updateItem(
            Long tripId,
            Long itemId,
            UpdateItineraryItemRequest request,
            String requesterEmail) {

        Trip trip = requireTrip(tripId);

        TripMember membership =
                requireMembership(tripId, requesterEmail);

        requireWritePermission(membership);

        ItineraryItem item =
                requireItemInTrip(tripId, itemId);

        if (!Objects.equals(
                item.getVersion(),
                request.getVersion())) {

            throw new ConcurrentUpdateException(
                    "The itinerary item has been modified. Please refresh and try again.");
        }

        validateTimeRange(
                request.getStartTime(),
                request.getEndTime());

        validateWithinTripDates(
                trip,
                request.getStartTime(),
                request.getEndTime());

        validateNoScheduleConflict(
                tripId,
                request.getStartTime(),
                request.getEndTime(),
                itemId);

        item.setTitle(request.getTitle());
        item.setLocation(request.getLocation());
        item.setType(request.getType());
        item.setStartTime(request.getStartTime());
        item.setEndTime(request.getEndTime());
        item.setNotes(request.getNotes());

        ItineraryItem savedItem =
                itineraryItemRepository.saveAndFlush(item);

        publishItineraryEvent(
                ItineraryEventType.UPDATED,
                tripId,
                savedItem.getId(),
                requesterEmail,
                savedItem);

        return savedItem;
    }

    // =========================
    // DELETE
    // =========================

    @Transactional
    public void deleteItem(
            Long tripId,
            Long itemId,
            String requesterEmail) {

        requireTrip(tripId);

        TripMember membership =
                requireMembership(tripId, requesterEmail);

        requireWritePermission(membership);

        ItineraryItem item =
                requireItemInTrip(tripId, itemId);

        itineraryItemRepository.delete(item);

        publishItineraryEvent(
                ItineraryEventType.DELETED,
                tripId,
                itemId,
                requesterEmail,
                null);
    }

    // =========================
    // EVENT PUBLISHING
    // =========================

    private void publishItineraryEvent(
            ItineraryEventType eventType,
            Long tripId,
            Long itemId,
            String requesterEmail,
            ItineraryItem item) {

        ItineraryEvent event = ItineraryEvent.builder()
                .eventType(eventType)
                .tripId(tripId)
                .itemId(itemId)
                .performedBy(requesterEmail)
                .item(item == null
                        ? null
                        : ItineraryItemResponse.from(item))
                .timestamp(LocalDateTime.now())
                .build();

        eventPublisher.publishEvent(event);
    }

    // =========================
    // TRIP / MEMBERSHIP HELPERS
    // =========================

    private Trip requireTrip(Long tripId) {

        return tripRepository.findById(tripId)
                .orElseThrow(() ->
                        new TripNotFoundException(
                                "Trip not found"));
    }

    private TripMember requireMembership(
            Long tripId,
            String requesterEmail) {

        return tripMemberRepository
                .findByTripIdAndUserEmail(
                        tripId,
                        requesterEmail)
                .orElseThrow(() ->
                        new ForbiddenTripActionException(
                                "You do not have access to this trip"));
    }

    private void requireWritePermission(
            TripMember membership) {

        if (membership.getRole() == TripRole.VIEWER) {
            throw new ForbiddenTripActionException(
                    "Viewers cannot modify the itinerary");
        }
    }

    // =========================
    // ITEM HELPER
    // =========================

    private ItineraryItem requireItemInTrip(
            Long tripId,
            Long itemId) {

        ItineraryItem item =
                itineraryItemRepository.findById(itemId)
                        .orElseThrow(() ->
                                new ItineraryItemNotFoundException(
                                        "Itinerary item not found"));

        if (!item.getTrip().getId().equals(tripId)) {
            throw new ItineraryItemNotFoundException(
                    "Itinerary item not found in this trip");
        }

        return item;
    }

    // =========================
    // VALIDATION HELPERS
    // =========================

    private void validateTimeRange(
            LocalDateTime startTime,
            LocalDateTime endTime) {

        if (!endTime.isAfter(startTime)) {
            throw new InvalidItineraryTimeException(
                    "End time must be after start time");
        }
    }

    private void validateWithinTripDates(
            Trip trip,
            LocalDateTime startTime,
            LocalDateTime endTime) {

        if (startTime.toLocalDate()
                    .isBefore(trip.getStartDate())
                || endTime.toLocalDate()
                    .isAfter(trip.getEndDate())) {

            throw new ItineraryOutsideTripDatesException(
                    "Itinerary item must be within the trip dates");
        }
    }

    private void validateNoScheduleConflict(
            Long tripId,
            LocalDateTime startTime,
            LocalDateTime endTime,
            Long excludedItemId) {

        List<ItineraryItem> existingItems =
                itineraryItemRepository.findByTripId(tripId);

        for (ItineraryItem existingItem : existingItems) {

            if (excludedItemId != null
                    && existingItem.getId().equals(excludedItemId)) {
                continue;
            }

            boolean overlaps =
                    startTime.isBefore(
                            existingItem.getEndTime())
                            && endTime.isAfter(
                                    existingItem.getStartTime());

            if (overlaps) {
                throw new ItineraryConflictException(
                        "Itinerary item conflicts with an existing schedule");
            }
        }
    }
}