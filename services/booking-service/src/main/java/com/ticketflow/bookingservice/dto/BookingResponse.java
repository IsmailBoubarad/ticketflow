package com.ticketflow.bookingservice.dto;

import com.ticketflow.bookingservice.entities.Booking;
import java.time.Instant;

public record BookingResponse(
        Long id,
        Long eventId,
        String eventTitle,
        Long customerId,
        int quantity,
        Instant createdAt) {

    public static BookingResponse from(Booking b) {
        return new BookingResponse(b.getId(), b.getEventId(), b.getEventTitle(),
                b.getCustomerId(), b.getQuantity(), b.getCreatedAt());
    }
}
