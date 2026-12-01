package com.leagueline.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.leagueline.dto.TeamResponse;
import com.leagueline.service.TeamService;

@RestController
@RequestMapping("/api/manager")
@PreAuthorize("hasRole('TEAM_MANAGER')")
public class ManagerTeamController {

    private final TeamService teamService;

    public ManagerTeamController(TeamService teamService) {
        this.teamService = teamService;
    }

    @GetMapping("/team")
    public ResponseEntity<?> getMyTeam(Authentication authentication) {
        TeamResponse team = teamService.getMyTeam(authentication.getName());
        if (team == null) {
            return ResponseEntity.ok(Map.of("registered", false));
        }
        return ResponseEntity.ok(team);
    }

    @GetMapping("/team/registrations")
    public ResponseEntity<?> getMyRegistrations(Authentication authentication) {
        return ResponseEntity.ok(teamService.getMyRegistrations(authentication.getName()));
    }

    @PostMapping(value = "/team", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> registerTeam(
            Authentication authentication,
            @RequestParam("name") String name,
            @RequestParam("tag") String tag,
            @RequestParam("leagueId") Long leagueId,
            @RequestParam(value = "logo", required = false) MultipartFile logo) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(teamService.registerTeam(authentication.getName(), name, tag, leagueId, logo));
    }

    @GetMapping("/team/players")
    public ResponseEntity<?> getMyRoster(Authentication authentication) {
        return ResponseEntity.ok(teamService.getMyRoster(authentication.getName()));
    }

    @PostMapping(value = "/team/players", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> addPlayer(
            Authentication authentication,
            @RequestParam("ign") String ign,
            @RequestParam("realName") String realName,
            @RequestParam("role") String role,
            @RequestParam(value = "photo", required = false) MultipartFile photo) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(teamService.addPlayer(authentication.getName(), ign, realName, role, photo));
    }

    @DeleteMapping("/team/players/{id}")
    public ResponseEntity<?> removePlayer(@PathVariable Long id, Authentication authentication) {
        teamService.removePlayer(authentication.getName(), id);
        return ResponseEntity.ok(Map.of("message", "Player removed from roster."));
    }
}