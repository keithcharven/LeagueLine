package com.leagueline.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.leagueline.dto.CreateMatchRequest;
import com.leagueline.dto.RescheduleMatchRequest;
import com.leagueline.service.MatchService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/organizer/matches")
@PreAuthorize("hasRole('ORGANIZER')")
public class OrganizerMatchController {

    private final MatchService matchService;

    public OrganizerMatchController(MatchService matchService) {
        this.matchService = matchService;
    }

    @GetMapping
    public ResponseEntity<?> listMatches(@RequestParam(required = false) Long leagueId) {
        return ResponseEntity.ok(matchService.getOrganizerMatches(leagueId));
    }

    @GetMapping("/approved-teams")
    public ResponseEntity<?> getApprovedTeams(@RequestParam Long leagueId) {
        return ResponseEntity.ok(matchService.getApprovedTeamsForLeague(leagueId));
    }

    @PostMapping
    public ResponseEntity<?> scheduleMatch(
            Authentication authentication,
            @Valid @RequestBody CreateMatchRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(matchService.scheduleMatch(authentication.getName(), request));
    }

    @PatchMapping("/{id}/reschedule")
    public ResponseEntity<?> rescheduleMatch(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody RescheduleMatchRequest request) {
        return ResponseEntity.ok(matchService.rescheduleMatch(authentication.getName(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteMatch(@PathVariable Long id, Authentication authentication) {
        matchService.deleteMatch(authentication.getName(), id);
        return ResponseEntity.ok(Map.of("message", "Scheduled match deleted."));
    }
}