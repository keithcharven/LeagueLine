package com.leagueline.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.leagueline.service.LeagueService;
import com.leagueline.service.MatchService;
import com.leagueline.service.ResultService;

@RestController
@RequestMapping("/api")
public class PublicLeagueController {

    private final LeagueService leagueService;
    private final MatchService matchService;
    private final ResultService resultService;

    public PublicLeagueController(
            LeagueService leagueService,
            MatchService matchService,
            ResultService resultService) {
        this.leagueService = leagueService;
        this.matchService = matchService;
        this.resultService = resultService;
    }

    @GetMapping("/health")
    public ResponseEntity<?> health() {
        return ResponseEntity.ok(Map.of("status", "UP", "service", "LeagueLine API"));
    }

    @GetMapping("/leagues")
    public ResponseEntity<?> getLeagues(
            @RequestParam(required = false) String game,
            @RequestParam(required = false) Integer page,
            @RequestParam(defaultValue = "10") int size) {
        if (page != null) {
            return ResponseEntity.ok(leagueService.getLeaguesPage(game, page, size));
        }
        return ResponseEntity.ok(leagueService.getAllLeagues(game));
    }

    @GetMapping("/leagues/{id}")
    public ResponseEntity<?> getLeague(@PathVariable Long id) {
        return ResponseEntity.ok(leagueService.getLeagueById(id));
    }

    @GetMapping("/leagues/{id}/standings")
    public ResponseEntity<?> getStandings(@PathVariable Long id) {
        return ResponseEntity.ok(resultService.getLeagueStandings(id));
    }

    @GetMapping("/leagues/{id}/matches")
    public ResponseEntity<?> getMatches(@PathVariable Long id) {
        return ResponseEntity.ok(matchService.getLeagueMatches(id));
    }

    @GetMapping("/leagues/{id}/leaderboard")
    public ResponseEntity<?> getLeaderboard(@PathVariable Long id) {
        return ResponseEntity.ok(resultService.getLeagueLeaderboard(id));
    }
}