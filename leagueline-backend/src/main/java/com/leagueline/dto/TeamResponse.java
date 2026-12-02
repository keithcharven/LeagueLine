package com.leagueline.dto;

import java.time.Instant;
import java.util.List;

import com.leagueline.model.Team;

public record TeamResponse(
        Long id,
        String name,
        String tag,
        String logo,
        String managerName,
        Instant createdAt,
        List<PlayerResponse> players
) {
    public static TeamResponse from(Team team, List<PlayerResponse> players) {
        return new TeamResponse(
                team.getId(),
                team.getName(),
                team.getTag(),
                team.getLogoUrl(),
                team.getManager().getFullName(),
                team.getCreatedAt(),
                players
        );
    }
}