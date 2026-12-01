package com.leagueline.dto;

import java.time.Instant;
import java.util.List;

import com.leagueline.model.TeamRegistration;

public record RegistrationResponse(
        Long id,
        Long leagueId,
        String leagueName,
        String leagueGame,
        String leagueSeason,
        Long teamId,
        String teamName,
        String teamTag,
        String teamLogo,
        String managerName,
        String managerEmail,
        int playerCount,
        List<PlayerResponse> players,
        String status,
        String remarks,
        Instant submittedAt,
        Instant reviewedAt
) {
    public static RegistrationResponse from(TeamRegistration reg, List<PlayerResponse> players) {
        return new RegistrationResponse(
                reg.getId(),
                reg.getLeague().getId(),
                reg.getLeague().getName(),
                reg.getLeague().getGame(),
                reg.getLeague().getSeason(),
                reg.getTeam().getId(),
                reg.getTeam().getName(),
                reg.getTeam().getTag(),
                reg.getTeam().getLogoUrl(),
                reg.getTeam().getManager().getFullName(),
                reg.getTeam().getManager().getEmail(),
                players.size(),
                players,
                reg.getStatus().name(),
                reg.getRemarks(),
                reg.getSubmittedAt(),
                reg.getReviewedAt()
        );
    }
}