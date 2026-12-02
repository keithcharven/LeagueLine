package com.leagueline.dto;

import com.leagueline.model.Player;

public record PlayerResponse(
        Long id,
        Long teamId,
        String ign,
        String realName,
        String role,
        String photo
) {
    public static PlayerResponse from(Player p) {
        return new PlayerResponse(
                p.getId(),
                p.getTeam().getId(),
                p.getIgn(),
                p.getRealName(),
                p.getRole(),
                p.getPhotoUrl()
        );
    }
}