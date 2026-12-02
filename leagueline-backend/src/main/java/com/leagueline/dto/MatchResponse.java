package com.leagueline.dto;

import java.time.Instant;
import java.time.LocalDateTime;

import com.leagueline.model.MatchSeries;

public record MatchResponse(
        Long id,
        Long leagueId,
        String leagueName,
        String leagueGame,
        Long homeTeamId,
        String home,
        String homeTag,
        String homeLogo,
        Long awayTeamId,
        String away,
        String awayTag,
        String awayLogo,
        LocalDateTime at,
        String format,
        String status,
        Integer homeScore,
        Integer awayScore,
        Instant publishedAt
) {
    public static MatchResponse from(MatchSeries m) {
        return new MatchResponse(
                m.getId(),
                m.getLeague().getId(),
                m.getLeague().getName(),
                m.getLeague().getGame(),
                m.getHomeTeam().getId(),
                m.getHomeTeam().getName(),
                m.getHomeTeam().getTag(),
                m.getHomeTeam().getLogoUrl(),
                m.getAwayTeam().getId(),
                m.getAwayTeam().getName(),
                m.getAwayTeam().getTag(),
                m.getAwayTeam().getLogoUrl(),
                m.getScheduledAt(),
                m.getSeriesFormat(),
                m.getStatus().name(),
                m.getHomeScore(),
                m.getAwayScore(),
                m.getPublishedAt()
        );
    }
}