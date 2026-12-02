package com.leagueline.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.leagueline.model.Standing;

public interface StandingRepository extends JpaRepository<Standing, Long> {
    List<Standing> findByLeagueIdOrderByPointsDescWinRateDescWinsDesc(Long leagueId);
    Optional<Standing> findByLeagueIdAndTeamId(Long leagueId, Long teamId);
}