package com.leagueline.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.leagueline.service.TeamService;

@RestController
@RequestMapping("/api/teams")
public class PublicTeamController {

    private final TeamService teamService;

    public PublicTeamController(TeamService teamService) {
        this.teamService = teamService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getTeam(@PathVariable Long id) {
        return ResponseEntity.ok(teamService.getPublicTeam(id));
    }
}