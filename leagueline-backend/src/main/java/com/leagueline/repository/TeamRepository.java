package com.leagueline.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.leagueline.model.Team;

public interface TeamRepository extends JpaRepository<Team, Long> {
    Optional<Team> findByManagerUserId(Long managerId);
    Optional<Team> findByTagIgnoreCase(String tag);
}