package com.roamly.backend.dto;

import com.roamly.backend.entity.ItineraryEventType;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class ItineraryEvent {

    private ItineraryEventType eventType;

    private Long tripId;

    private Long itemId;

    private String performedBy;

    private ItineraryItemResponse item;

    private LocalDateTime timestamp;
}