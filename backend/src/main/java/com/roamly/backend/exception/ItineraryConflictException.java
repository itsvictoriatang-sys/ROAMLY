package com.roamly.backend.exception;

public class ItineraryConflictException
        extends RuntimeException {

    public ItineraryConflictException(String message) {
        super(message);
    }
}