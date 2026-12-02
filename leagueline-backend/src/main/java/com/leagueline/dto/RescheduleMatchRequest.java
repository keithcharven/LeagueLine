package com.leagueline.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;

public record RescheduleMatchRequest(
        @NotNull(message = "New match date and time is required.")
        LocalDateTime scheduledAt,

        String seriesFormat
) {}