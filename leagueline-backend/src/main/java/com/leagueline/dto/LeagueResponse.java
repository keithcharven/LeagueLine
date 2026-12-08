package com.leagueline.dto;

import java.time.Instant;
import java.time.LocalDate;

import com.leagueline.model.League;
import com.leagueline.model.LeagueStatus;

public record LeagueResponse(
        Long id,
        String name,
        String game,
        String season,
        String description,
        LocalDate startDate,
        LocalDate endDate,
        String defaultSeriesFormat,
        String bannerUrl,
        LeagueStatus status,
        int teams,
        Long organizerId,
        Instant createdAt
) {
    public static LeagueResponse from(League league) {
        return new LeagueResponse(
                league.getId(),
                league.getName(),
                league.getGame(),
                league.getSeason(),
                league.getDescription(),
                league.getStartDate(),
                league.getEndDate(),
                league.getDefaultSeriesFormat(),
                league.getBannerUrl(),
                league.getStatus(),
                league.getTeams(),
                league.getOrganizerId(),
                league.getCreatedAt()
        );
    }
}