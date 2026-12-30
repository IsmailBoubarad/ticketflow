package com.ticketflow.eventservice.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import com.ticketflow.eventservice.entities.EventStatus;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventRequest(
        @NotBlank String title,
        @NotBlank String venue,
        @NotNull @Future LocalDateTime date,
        @Positive int capacity,
        @Size(max = 2000) String description,
        @PositiveOrZero BigDecimal price,
        EventStatus status) {

    /** Optional fields: free and published unless stated otherwise. */
    public EventRequest {
        price = price == null ? BigDecimal.ZERO : price;
        status = status == null ? EventStatus.PUBLISHED : status;
    }
}
