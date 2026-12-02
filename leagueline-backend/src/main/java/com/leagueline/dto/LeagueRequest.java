package com.leagueline.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LeagueRequest(
        @NotBlank(message = "League title is required.")
        @Size(min = 3, max = 200, message = "League title must be between 3 and 200 characters.")
        String name,

        @NotBlank(message = "Game category is required.")
        String game,

        @NotBlank(message = "Season name is required.")
        @Size(min = 2, max = 100, message = "Season name must be between 2 and 100 characters.")
        String season,

        @Size(max = 1000, message = "Description must be at most 1000 characters.")
        String description,

        String defaultSeriesFormat,

        @NotNull(message = "Start date is required.")
        LocalDate startDate,

        @NotNull(message = "End date is required.")
        LocalDate endDate,

        @Size(max = 500, message = "Banner URL is too long.")
        String bannerUrl
) {}