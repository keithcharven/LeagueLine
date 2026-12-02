package com.leagueline.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.leagueline.model.PlayerMatchStat;

public interface PlayerMatchStatRepository extends JpaRepository<PlayerMatchStat, Long> {
    List<PlayerMatchStat> findByMatchId(Long matchId);
    Optional<PlayerMatchStat> findByMatchIdAndPlayerId(Long matchId, Long playerId);
    List<PlayerMatchStat> findByMatchLeagueIdAndOfficialTrue(Long leagueId);
}