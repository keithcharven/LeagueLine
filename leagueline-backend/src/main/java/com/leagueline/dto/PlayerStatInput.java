package com.leagueline.dto;

public record PlayerStatInput(
        Long playerId,
        String ign,
        Integer k,
        Integer d,
        Integer a
) {}