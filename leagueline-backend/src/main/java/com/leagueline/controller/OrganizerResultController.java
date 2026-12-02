package com.leagueline.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.leagueline.dto.PublishResultRequest;
import com.leagueline.service.ResultService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/organizer/results")
@PreAuthorize("hasRole('ORGANIZER')")
public class OrganizerResultController {

    private final ResultService resultService;

    public OrganizerResultController(ResultService resultService) {
        this.resultService = resultService;
    }

    @GetMapping("/pending")
    public ResponseEntity<?> getPendingResults(Authentication authentication) {
        return ResponseEntity.ok(resultService.getPendingResults(authentication.getName()));
    }

    @PostMapping("/{id}/publish")
    public ResponseEntity<?> publishResult(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody PublishResultRequest request) {
        return ResponseEntity.ok(resultService.publishResult(authentication.getName(), id, request));
    }
}