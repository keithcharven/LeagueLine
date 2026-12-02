package com.leagueline.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.leagueline.model.ResultProof;

public interface ResultProofRepository extends JpaRepository<ResultProof, Long> {
    List<ResultProof> findByMatchIdOrderByGameNoAsc(Long matchId);
    Optional<ResultProof> findByMatchIdAndGameNo(Long matchId, int gameNo);
}