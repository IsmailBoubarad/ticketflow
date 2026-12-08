package com.ticketflow.eventservice.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDateTime;

public record EventRequest(
        @NotBlank String title,
        @NotBlank String venue,
        @NotNull @Future LocalDateTime date,
        @Positive int capacity) {
}
