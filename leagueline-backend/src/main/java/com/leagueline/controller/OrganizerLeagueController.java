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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.leagueline.dto.LeagueRequest;
import com.leagueline.dto.UpdateLeagueStatusRequest;
import com.leagueline.service.LeagueService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/organizer/leagues")
@PreAuthorize("hasRole('ORGANIZER')")
public class OrganizerLeagueController {

    private final LeagueService leagueService;

    public OrganizerLeagueController(LeagueService leagueService) {
        this.leagueService = leagueService;
    }

    @GetMapping
    public ResponseEntity<?> listLeagues(
            @RequestParam(required = false) String game,
            @RequestParam(required = false) Integer page,
            @RequestParam(defaultValue = "10") int size) {
        if (page != null) {
            return ResponseEntity.ok(leagueService.getLeaguesPage(game, page, size));
        }
        return ResponseEntity.ok(leagueService.getAllLeagues(game));
    }

    @PostMapping
    public ResponseEntity<?> createLeague(
            Authentication authentication,
            @Valid @RequestBody LeagueRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(leagueService.createLeague(authentication.getName(), request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateLeague(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody LeagueRequest request) {
        return ResponseEntity.ok(leagueService.updateLeague(authentication.getName(), id, request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<?> updateLeagueStatus(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody UpdateLeagueStatusRequest request) {
        return ResponseEntity.ok(leagueService.updateLeagueStatus(authentication.getName(), id, request.status()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteLeague(@PathVariable Long id, Authentication authentication) {
        leagueService.deleteLeague(authentication.getName(), id);
        return ResponseEntity.ok(Map.of("message", "League deleted successfully."));
    }
}