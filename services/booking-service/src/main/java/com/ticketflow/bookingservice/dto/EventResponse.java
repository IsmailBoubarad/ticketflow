package com.ticketflow.bookingservice.dto;

import java.time.LocalDateTime;

/** Mirrors exactly the JSON returned by event-service GET /api/events/{id}. */
public record EventResponse(
        Long id,
        String title,
        String venue,
        LocalDateTime date,
        int capacity) {
}
