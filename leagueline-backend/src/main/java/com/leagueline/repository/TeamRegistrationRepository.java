package com.leagueline.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.leagueline.model.RegistrationStatus;
import com.leagueline.model.TeamRegistration;

public interface TeamRegistrationRepository extends JpaRepository<TeamRegistration, Long> {
    Optional<TeamRegistration> findByTeamIdAndLeagueId(Long teamId, Long leagueId);
    List<TeamRegistration> findByTeamIdOrderBySubmittedAtDesc(Long teamId);
    List<TeamRegistration> findAllByOrderBySubmittedAtDesc();
    List<TeamRegistration> findByStatusOrderBySubmittedAtDesc(RegistrationStatus status);
    List<TeamRegistration> findByLeagueIdAndStatusOrderBySubmittedAtAsc(Long leagueId, RegistrationStatus status);
    long countByLeagueIdAndStatus(Long leagueId, RegistrationStatus status);
}