package com.leagueline.model;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "leagues")
public class League {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "league_id")
    private Long id;

    @Column(name = "organizer_id")
    private Long organizerId;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "game_title", nullable = false, length = 100)
    private String game;

    @Column(nullable = false, length = 100)
    private String season;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "default_series_format", length = 10)
    private String defaultSeriesFormat = "BO3";

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "banner_url", length = 500)
    private String bannerUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private LeagueStatus status = LeagueStatus.REGISTRATION_OPEN;

    @Column(name = "team_count", nullable = false)
    private int teams = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
        if (this.defaultSeriesFormat == null || this.defaultSeriesFormat.isBlank()) {
            this.defaultSeriesFormat = "BO3";
        }
    }

    public League() {}

    public League(String name, String game, String season, LeagueStatus status, int teams) {
        this.name = name;
        this.game = game;
        this.season = season;
        this.status = status;
        this.teams = teams;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getOrganizerId() { return organizerId; }
    public void setOrganizerId(Long organizerId) { this.organizerId = organizerId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getGame() { return game; }
    public void setGame(String game) { this.game = game; }

    public String getSeason() { return season; }
    public void setSeason(String season) { this.season = season; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getDefaultSeriesFormat() { return defaultSeriesFormat; }
    public void setDefaultSeriesFormat(String defaultSeriesFormat) { this.defaultSeriesFormat = defaultSeriesFormat; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

    public String getBannerUrl() { return bannerUrl; }
    public void setBannerUrl(String bannerUrl) { this.bannerUrl = bannerUrl; }

    public LeagueStatus getStatus() { return status; }
    public void setStatus(LeagueStatus status) { this.status = status; }

    public int getTeams() { return teams; }
    public void setTeams(int teams) { this.teams = teams; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}