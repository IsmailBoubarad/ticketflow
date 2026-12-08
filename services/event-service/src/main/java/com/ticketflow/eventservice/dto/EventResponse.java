package com.ticketflow.eventservice.dto;

import com.ticketflow.eventservice.entities.Event;
import java.time.LocalDateTime;

public record EventResponse(
        Long id,
        String title,
        String venue,
        LocalDateTime date,
        int capacity) {

    public static EventResponse from(Event e) {
        return new EventResponse(e.getId(), e.getTitle(), e.getVenue(), e.getDate(), e.getCapacity());
    }
}
