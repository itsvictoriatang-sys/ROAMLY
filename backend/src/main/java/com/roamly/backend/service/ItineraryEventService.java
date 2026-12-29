package com.roamly.backend.service;

import com.roamly.backend.dto.ItineraryEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.core.annotation.Order;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
public class ItineraryEventService {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    ItineraryEventService.class);

    private final SimpMessagingTemplate messagingTemplate;

    public ItineraryEventService(
            SimpMessagingTemplate messagingTemplate) {

        this.messagingTemplate = messagingTemplate;
    }

    @Order(2)
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT)
    public void broadcastEvent(ItineraryEvent event) {

        String destination =
                "/topic/trips/"
                        + event.getTripId()
                        + "/itinerary";

        try {

            messagingTemplate.convertAndSend(
                    destination,
                    event);

        } catch (RuntimeException exception) {

            logger.error(
                    "Failed to broadcast itinerary event for trip {}",
                    event.getTripId(),
                    exception);
        }
    }
}