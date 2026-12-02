package com.leagueline.dto;

import java.time.Instant;
import java.util.List;

public record PendingResultResponse(
        Long id,
        Long leagueId,
        String league,
        String format,
        String home,
        String away,
        String submittedBy,
        Instant submittedAt,
        List<GameProofDto> games,
        List<PlayerKdaDto> players
) {
    public record GameProofDto(int n, String screenshot) {}

    public record PlayerKdaDto(
            Long playerId,
            String ign,
            String teamTag,
            int k,
            int d,
            int a
    ) {}
}