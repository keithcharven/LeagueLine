package com.leagueline.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.leagueline.service.MatchService;
import com.leagueline.service.ResultService;

@RestController
@RequestMapping("/api/manager/matches")
@PreAuthorize("hasRole('TEAM_MANAGER')")
public class ManagerMatchController {

    private final MatchService matchService;
    private final ResultService resultService;

    public ManagerMatchController(MatchService matchService, ResultService resultService) {
        this.matchService = matchService;
        this.resultService = resultService;
    }

    @GetMapping
    public ResponseEntity<?> getMyMatches(Authentication authentication) {
        return ResponseEntity.ok(matchService.getManagerMatches(authentication.getName()));
    }

    @PostMapping(value = "/{id}/proof", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> submitProof(
            @PathVariable Long id,
            Authentication authentication,
            @RequestParam("gameNo") int gameNo,
            @RequestParam("screenshot") MultipartFile screenshot,
            @RequestParam(value = "stats", required = false) String statsJson) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(resultService.submitProof(authentication.getName(), id, gameNo, screenshot, statsJson));
    }
}