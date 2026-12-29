package com.roamly.backend.exception;

public class ItineraryOutsideTripDatesException
        extends RuntimeException {

    public ItineraryOutsideTripDatesException(String message) {
        super(message);
    }
}