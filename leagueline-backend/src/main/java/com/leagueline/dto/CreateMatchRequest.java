package com.leagueline.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateMatchRequest(
        @NotNull(message = "League is required.")
        Long leagueId,

        @NotNull(message = "Home team is required.")
        Long homeTeamId,

        @NotNull(message = "Away team is required.")
        Long awayTeamId,

        @NotNull(message = "Match schedule date and time is required.")
        LocalDateTime scheduledAt,

        @NotBlank(message = "Series format is required.")
        String seriesFormat
) {}