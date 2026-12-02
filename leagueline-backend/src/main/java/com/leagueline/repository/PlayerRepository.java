package com.leagueline.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.leagueline.model.Player;

public interface PlayerRepository extends JpaRepository<Player, Long> {
    List<Player> findByTeamIdOrderByCreatedAtAsc(Long teamId);
    boolean existsByTeamIdAndIgnIgnoreCase(Long teamId, String ign);
}