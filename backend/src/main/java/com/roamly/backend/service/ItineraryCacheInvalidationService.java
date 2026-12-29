package com.roamly.backend.service;

import com.roamly.backend.dto.ItineraryEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
public class ItineraryCacheInvalidationService {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    ItineraryCacheInvalidationService.class);

    private final CacheManager cacheManager;

    public ItineraryCacheInvalidationService(
            CacheManager cacheManager) {

        this.cacheManager = cacheManager;
    }

    @Order(1)
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT)
    public void invalidateCache(ItineraryEvent event) {

        try {

            Cache cache =
                    cacheManager.getCache("itineraries");

            if (cache != null) {

                cache.evict(event.getTripId());
            }

        } catch (RuntimeException exception) {

            logger.warn(
                    "Failed to invalidate itinerary cache for trip {}",
                    event.getTripId(),
                    exception);
        }
    }
}