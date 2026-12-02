package com.leagueline.dto;

public record StandingResponse(
        int rank,
        Long teamId,
        String team,
        String tag,
        String logo,
        int played,
        int wins,
        int losses,
        int points,
        double winRate
) {}