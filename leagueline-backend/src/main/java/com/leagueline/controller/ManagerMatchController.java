package com.leagueline.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.leagueline.service.MatchService;

@RestController
@RequestMapping("/api/manager/matches")
@PreAuthorize("hasRole('TEAM_MANAGER')")
public class ManagerMatchController {

    private final MatchService matchService;

    public ManagerMatchController(MatchService matchService) {
        this.matchService = matchService;
    }

    @GetMapping
    public ResponseEntity<?> getMyMatches(Authentication authentication) {
        return ResponseEntity.ok(matchService.getManagerMatches(authentication.getName()));
    }
}