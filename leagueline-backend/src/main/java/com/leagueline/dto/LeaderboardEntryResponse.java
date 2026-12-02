package com.leagueline.dto;

public record LeaderboardEntryResponse(
        int rank,
        Long playerId,
        String ign,
        String role,
        String photo,
        Long teamId,
        String team,
        String teamTag,
        int gamesPlayed,
        int kills,
        int deaths,
        int assists,
        double kda
) {}