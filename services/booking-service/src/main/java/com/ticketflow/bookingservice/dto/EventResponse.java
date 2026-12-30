package com.ticketflow.bookingservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** The fields we need from the JSON returned by event-service GET /api/events/{id}. */
public record EventResponse(
        Long id,
        String title,
        String venue,
        LocalDateTime date,
        int capacity,
        BigDecimal price) {
}
