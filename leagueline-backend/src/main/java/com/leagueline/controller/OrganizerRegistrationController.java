package com.leagueline.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.leagueline.dto.ReviewRegistrationRequest;
import com.leagueline.service.TeamService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/organizer/registrations")
@PreAuthorize("hasRole('ORGANIZER')")
public class OrganizerRegistrationController {

    private final TeamService teamService;

    public OrganizerRegistrationController(TeamService teamService) {
        this.teamService = teamService;
    }

    @GetMapping
    public ResponseEntity<?> listRegistrations(@RequestParam(required = false) String status) {
        return ResponseEntity.ok(teamService.getOrganizerRegistrations(status));
    }

    @PatchMapping("/{id}/review")
    public ResponseEntity<?> reviewRegistration(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody ReviewRegistrationRequest request) {
        return ResponseEntity.ok(teamService.reviewRegistration(authentication.getName(), id, request));
    }
}