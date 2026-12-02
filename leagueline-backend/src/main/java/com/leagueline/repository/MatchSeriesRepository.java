package com.leagueline.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.leagueline.model.MatchSeries;
import com.leagueline.model.MatchStatus;

public interface MatchSeriesRepository extends JpaRepository<MatchSeries, Long> {
    List<MatchSeries> findAllByOrderByScheduledAtAsc();
    List<MatchSeries> findByLeagueIdOrderByScheduledAtAsc(Long leagueId);
    List<MatchSeries> findByHomeTeamIdOrAwayTeamIdOrderByScheduledAtAsc(Long homeTeamId, Long awayTeamId);
    List<MatchSeries> findByStatusOrderByScheduledAtAsc(MatchStatus status);
}