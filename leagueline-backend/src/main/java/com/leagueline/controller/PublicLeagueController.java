package com.leagueline.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.leagueline.service.LeagueService;

@RestController
@RequestMapping("/api")
public class PublicLeagueController {

    private final LeagueService leagueService;

    public PublicLeagueController(LeagueService leagueService) {
        this.leagueService = leagueService;
    }

    @GetMapping("/health")
    public ResponseEntity<?> health() {
        return ResponseEntity.ok(Map.of("status", "UP", "service", "LeagueLine API"));
    }

    @GetMapping("/leagues")
    public ResponseEntity<?> getLeagues(@RequestParam(required = false) String game) {
        return ResponseEntity.ok(leagueService.getAllLeagues(game));
    }

    @GetMapping("/leagues/{id}")
    public ResponseEntity<?> getLeague(@PathVariable Long id) {
        return ResponseEntity.ok(leagueService.getLeagueById(id));
    }

    @GetMapping("/leagues/{id}/standings")
    public ResponseEntity<?> getStandings(@PathVariable Long id) {
        return ResponseEntity.ok(List.of());
    }

    @GetMapping("/leagues/{id}/matches")
    public ResponseEntity<?> getMatches(@PathVariable Long id) {
        return ResponseEntity.ok(List.of());
    }

    @GetMapping("/leagues/{id}/leaderboard")
    public ResponseEntity<?> getLeaderboard(@PathVariable Long id) {
        return ResponseEntity.ok(List.of());
    }
}