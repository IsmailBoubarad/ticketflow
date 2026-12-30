package com.ticketflow.bookingservice.dto;

public record AvailabilityResponse(Long eventId, int capacity, int held, int remaining) {
}
