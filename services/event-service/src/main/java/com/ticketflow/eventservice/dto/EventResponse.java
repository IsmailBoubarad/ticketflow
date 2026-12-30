package com.ticketflow.eventservice.dto;

import com.ticketflow.eventservice.entities.Event;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

public record EventResponse(
        Long id,
        String title,
        String venue,
        LocalDateTime date,
        int capacity,
        /* Same moment as "date", which is stored in UTC */
        Instant startsAt,
        String description,
        BigDecimal price,
        String status) {

    public static EventResponse from(Event e) {
        return new EventResponse(e.getId(), e.getTitle(), e.getVenue(), e.getDate(), e.getCapacity(),
                e.getDate().toInstant(ZoneOffset.UTC), e.getDescription(), e.getPrice(), e.getStatus().name());
    }
}
