package com.leagueline.dto;

import com.leagueline.model.LeagueStatus;

import jakarta.validation.constraints.NotNull;

public record UpdateLeagueStatusRequest(
        @NotNull(message = "League status is required.")
        LeagueStatus status
) {}