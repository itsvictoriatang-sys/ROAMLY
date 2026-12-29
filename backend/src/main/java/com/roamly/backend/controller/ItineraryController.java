package com.roamly.backend.controller;

import com.roamly.backend.dto.CreateItineraryItemRequest;
import com.roamly.backend.dto.UpdateItineraryItemRequest;
import com.roamly.backend.dto.ItineraryItemResponse;
import com.roamly.backend.entity.ItineraryItem;
import com.roamly.backend.service.ItineraryService;
import com.roamly.backend.service.ItineraryQueryService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/trips/{tripId}/itinerary")
public class ItineraryController {

    private final ItineraryService itineraryService;
    private final ItineraryQueryService itineraryQueryService;

    public ItineraryController(
            ItineraryService itineraryService,
            ItineraryQueryService itineraryQueryService) {

        this.itineraryService = itineraryService;
        this.itineraryQueryService = itineraryQueryService;
    }

    // =========================
    // CREATE
    // =========================

    @PostMapping
    public ResponseEntity<ItineraryItemResponse> createItem(
            @PathVariable Long tripId,
            @Valid @RequestBody CreateItineraryItemRequest request,
            Authentication authentication) {

        String requesterEmail = authentication.getName();

        ItineraryItem item = itineraryService.createItem(
                tripId,
                request,
                requesterEmail
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ItineraryItemResponse.from(item));
    }

    // =========================
    // READ
    // =========================

    @GetMapping
    public ResponseEntity<List<ItineraryItemResponse>> getItems(
            @PathVariable Long tripId,
            Authentication authentication) {

        String requesterEmail = authentication.getName();

        List<ItineraryItemResponse> items =
                itineraryQueryService.getItems(
                        tripId,
                        requesterEmail
                );

        return ResponseEntity.ok(items);
    }

    // =========================
    // UPDATE
    // =========================

    @PutMapping("/{itemId}")
    public ResponseEntity<ItineraryItemResponse> updateItem(
            @PathVariable Long tripId,
            @PathVariable Long itemId,
            @Valid @RequestBody UpdateItineraryItemRequest request,
            Authentication authentication) {

        String requesterEmail = authentication.getName();

        ItineraryItem item = itineraryService.updateItem(
                tripId,
                itemId,
                request,
                requesterEmail
        );

        return ResponseEntity.ok(
                ItineraryItemResponse.from(item));
    }

    // =========================
    // DELETE
    // =========================

    @DeleteMapping("/{itemId}")
    public ResponseEntity<Void> deleteItem(
            @PathVariable Long tripId,
            @PathVariable Long itemId,
            Authentication authentication) {

        String requesterEmail = authentication.getName();

        itineraryService.deleteItem(
                tripId,
                itemId,
                requesterEmail
        );

        return ResponseEntity.noContent().build();
    }
}