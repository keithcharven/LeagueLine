package com.leagueline.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.leagueline.dto.LeaderboardEntryResponse;
import com.leagueline.dto.MatchResponse;
import com.leagueline.dto.PendingResultResponse;
import com.leagueline.dto.PlayerStatInput;
import com.leagueline.dto.PublishResultRequest;
import com.leagueline.dto.StandingResponse;
import com.leagueline.exception.ApiException;
import com.leagueline.model.League;
import com.leagueline.model.MatchSeries;
import com.leagueline.model.MatchStatus;
import com.leagueline.model.Player;
import com.leagueline.model.PlayerMatchStat;
import com.leagueline.model.ProofStatus;
import com.leagueline.model.RegistrationStatus;
import com.leagueline.model.ResultProof;
import com.leagueline.model.Standing;
import com.leagueline.model.Team;
import com.leagueline.model.TeamRegistration;
import com.leagueline.model.User;
import com.leagueline.repository.LeagueRepository;
import com.leagueline.repository.MatchSeriesRepository;
import com.leagueline.repository.PlayerMatchStatRepository;
import com.leagueline.repository.PlayerRepository;
import com.leagueline.repository.ResultProofRepository;
import com.leagueline.repository.StandingRepository;
import com.leagueline.repository.TeamRegistrationRepository;
import com.leagueline.repository.TeamRepository;
import com.leagueline.repository.UserRepository;

@Service
public class ResultService {

    private static final int POINTS_PER_WIN = 3;

    private final MatchSeriesRepository matchRepository;
    private final ResultProofRepository proofRepository;
    private final PlayerMatchStatRepository statRepository;
    private final StandingRepository standingRepository;
    private final LeagueRepository leagueRepository;
    private final TeamRepository teamRepository;
    private final TeamRegistrationRepository registrationRepository;
    private final PlayerRepository playerRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final NotificationMailService mailService;
    private final ObjectMapper objectMapper;

    public ResultService(
            MatchSeriesRepository matchRepository,
            ResultProofRepository proofRepository,
            PlayerMatchStatRepository statRepository,
            StandingRepository standingRepository,
            LeagueRepository leagueRepository,
            TeamRepository teamRepository,
            TeamRegistrationRepository registrationRepository,
            PlayerRepository playerRepository,
            UserRepository userRepository,
            FileStorageService fileStorageService,
            NotificationMailService mailService,
            ObjectMapper objectMapper) {
        this.matchRepository = matchRepository;
        this.proofRepository = proofRepository;
        this.statRepository = statRepository;
        this.standingRepository = standingRepository;
        this.leagueRepository = leagueRepository;
        this.teamRepository = teamRepository;
        this.registrationRepository = registrationRepository;
        this.playerRepository = playerRepository;
        this.userRepository = userRepository;
        this.fileStorageService = fileStorageService;
        this.mailService = mailService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Map<String, Object> submitProof(
            String managerEmail,
            Long matchId,
            int gameNo,
            MultipartFile screenshot,
            String statsJson) {

        User manager = findUser(managerEmail);
        Team managerTeam = teamRepository.findByManagerUserId(manager.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "You do not have a registered team."));

        MatchSeries match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found."));

        boolean isParticipant = match.getHomeTeam().getId().equals(managerTeam.getId())
                || match.getAwayTeam().getId().equals(managerTeam.getId());
        if (!isParticipant) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only submit proof for your own team's matches.");
        }

        if (match.getStatus() == MatchStatus.COMPLETED || match.getStatus() == MatchStatus.CANCELLED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot submit proof for a completed or cancelled match.");
        }

        int maxGames = maxGamesForFormat(match.getSeriesFormat());
        if (gameNo < 1 || gameNo > maxGames) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Game number must be between 1 and " + maxGames + " for a " + match.getSeriesFormat() + " series.");
        }

        if (screenshot == null || screenshot.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A match result screenshot is required.");
        }

        String screenshotUrl = fileStorageService.storeImage(screenshot);

        ResultProof proof = proofRepository.findByMatchIdAndGameNo(matchId, gameNo)
                .orElseGet(ResultProof::new);
        proof.setMatch(match);
        proof.setGameNo(gameNo);
        proof.setSubmittedBy(manager);
        proof.setScreenshotUrl(screenshotUrl);
        proof.setStatus(ProofStatus.PENDING);
        proof.setSubmittedAt(Instant.now());
        proofRepository.save(proof);

        if (statsJson != null && !statsJson.isBlank()) {
            saveProvisionalStats(match, managerTeam.getId(), statsJson);
        }

        match.setStatus(MatchStatus.AWAITING_VERIFICATION);
        matchRepository.save(match);

        notifyOrganizerOfProof(match, manager, gameNo);

        return Map.of(
                "matchId", match.getId(),
                "gameNo", gameNo,
                "screenshotUrl", screenshotUrl,
                "status", match.getStatus().name()
        );
    }

    @Transactional(readOnly = true)
    public List<PendingResultResponse> getPendingResults(String organizerEmail) {
        User organizer = findUser(organizerEmail);
        List<MatchSeries> pendingMatches = matchRepository
                .findByStatusOrderByScheduledAtAsc(MatchStatus.AWAITING_VERIFICATION);

        List<PendingResultResponse> results = new ArrayList<>();
        for (MatchSeries match : pendingMatches) {
            Long leagueOwnerId = match.getLeague().getOrganizerId();
            if (leagueOwnerId != null && !leagueOwnerId.equals(organizer.getUserId())) {
                continue;
            }

            List<ResultProof> proofs = proofRepository.findByMatchIdOrderByGameNoAsc(match.getId());
            if (proofs.isEmpty()) {
                continue;
            }

            List<PendingResultResponse.GameProofDto> games = proofs.stream()
                    .map(p -> new PendingResultResponse.GameProofDto(p.getGameNo(), p.getScreenshotUrl()))
                    .toList();

            ResultProof latestProof = proofs.stream()
                    .max(Comparator.comparing(ResultProof::getSubmittedAt))
                    .orElse(proofs.get(0));

            Map<Long, PlayerMatchStat> existingStats = new HashMap<>();
            for (PlayerMatchStat s : statRepository.findByMatchId(match.getId())) {
                existingStats.put(s.getPlayer().getId(), s);
            }

            List<PendingResultResponse.PlayerKdaDto> players = new ArrayList<>();
            appendTeamPlayers(players, match.getHomeTeam(), existingStats);
            appendTeamPlayers(players, match.getAwayTeam(), existingStats);

            results.add(new PendingResultResponse(
                    match.getId(),
                    match.getLeague().getId(),
                    match.getLeague().getName(),
                    match.getSeriesFormat(),
                    match.getHomeTeam().getName(),
                    match.getAwayTeam().getName(),
                    latestProof.getSubmittedBy().getFullName(),
                    latestProof.getSubmittedAt(),
                    games,
                    players
            ));
        }

        return results;
    }

    @Transactional
    public MatchResponse publishResult(String organizerEmail, Long matchId, PublishResultRequest request) {
        User organizer = findUser(organizerEmail);
        MatchSeries match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match series not found."));

        Long leagueOwnerId = match.getLeague().getOrganizerId();
        if (leagueOwnerId != null && !leagueOwnerId.equals(organizer.getUserId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only verify results for your own leagues.");
        }

        if (match.getStatus() == MatchStatus.COMPLETED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This match result has already been published.");
        }

        validateSeriesScore(match.getSeriesFormat(), request.homeScore(), request.awayScore());

        Instant now = Instant.now();
        match.setHomeScore(request.homeScore());
        match.setAwayScore(request.awayScore());
        match.setStatus(MatchStatus.COMPLETED);
        match.setPublishedAt(now);
        match = matchRepository.save(match);

        List<ResultProof> proofs = proofRepository.findByMatchIdOrderByGameNoAsc(matchId);
        for (ResultProof proof : proofs) {
            proof.setStatus(ProofStatus.VERIFIED);
            proof.setVerifiedBy(organizer);
            proof.setVerifiedAt(now);
        }
        proofRepository.saveAll(proofs);

        saveOfficialPlayerStats(match, request.players());
        recalculateLeagueStandings(match.getLeague());
        notifyManagersOfPublication(match);

        return MatchResponse.from(match);
    }

    @Transactional(readOnly = true)
    public List<StandingResponse> getLeagueStandings(Long leagueId) {
        if (!leagueRepository.existsById(leagueId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "League not found.");
        }

        Map<Long, Standing> savedMap = new HashMap<>();
        for (Standing s : standingRepository.findByLeagueIdOrderByPointsDescWinRateDescWinsDesc(leagueId)) {
            savedMap.put(s.getTeam().getId(), s);
        }

        List<Team> approvedTeams = registrationRepository
                .findByLeagueIdAndStatusOrderBySubmittedAtAsc(leagueId, RegistrationStatus.APPROVED)
                .stream()
                .map(TeamRegistration::getTeam)
                .toList();

        List<StandingResponse> rows = new ArrayList<>();
        for (Team team : approvedTeams) {
            Standing s = savedMap.get(team.getId());
            rows.add(new StandingResponse(
                    0,
                    team.getId(),
                    team.getName(),
                    team.getTag(),
                    team.getLogoUrl(),
                    s != null ? s.getMatchesPlayed() : 0,
                    s != null ? s.getWins() : 0,
                    s != null ? s.getLosses() : 0,
                    s != null ? s.getPoints() : 0,
                    s != null ? s.getWinRate() : 0.0
            ));
        }

        rows.sort(Comparator
                .comparingInt(StandingResponse::points).reversed()
                .thenComparing(Comparator.comparingDouble(StandingResponse::winRate).reversed())
                .thenComparing(Comparator.comparingInt(StandingResponse::wins).reversed())
                .thenComparing(StandingResponse::team, String.CASE_INSENSITIVE_ORDER));

        List<StandingResponse> ranked = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            StandingResponse r = rows.get(i);
            ranked.add(new StandingResponse(
                    i + 1,
                    r.teamId(),
                    r.team(),
                    r.tag(),
                    r.logo(),
                    r.played(),
                    r.wins(),
                    r.losses(),
                    r.points(),
                    r.winRate()
            ));
        }
        return ranked;
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntryResponse> getLeagueLeaderboard(Long leagueId) {
        if (!leagueRepository.existsById(leagueId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "League not found.");
        }

        List<PlayerMatchStat> officialStats = statRepository.findByMatchLeagueIdAndOfficialTrue(leagueId);
        Map<Long, PlayerAccumulator> totals = new LinkedHashMap<>();

        for (PlayerMatchStat stat : officialStats) {
            Player player = stat.getPlayer();
            PlayerAccumulator acc = totals.computeIfAbsent(player.getId(), id -> new PlayerAccumulator(player));
            acc.gamesPlayed += 1;
            acc.kills += stat.getKills();
            acc.deaths += stat.getDeaths();
            acc.assists += stat.getAssists();
        }

        List<LeaderboardEntryResponse> entries = new ArrayList<>();
        for (PlayerAccumulator acc : totals.values()) {
            double kda = acc.deaths == 0
                    ? (double) (acc.kills + acc.assists)
                    : Math.round(((acc.kills + acc.assists) * 100.0) / acc.deaths) / 100.0;

            entries.add(new LeaderboardEntryResponse(
                    0,
                    acc.player.getId(),
                    acc.player.getIgn(),
                    acc.player.getRole(),
                    acc.player.getPhotoUrl(),
                    acc.player.getTeam().getId(),
                    acc.player.getTeam().getName(),
                    acc.player.getTeam().getTag(),
                    acc.gamesPlayed,
                    acc.kills,
                    acc.deaths,
                    acc.assists,
                    kda
            ));
        }

        entries.sort(Comparator
                .comparingDouble(LeaderboardEntryResponse::kda).reversed()
                .thenComparing(Comparator.comparingInt(LeaderboardEntryResponse::kills).reversed())
                .thenComparing(Comparator.comparingInt(LeaderboardEntryResponse::assists).reversed())
                .thenComparing(LeaderboardEntryResponse::ign, String.CASE_INSENSITIVE_ORDER));

        List<LeaderboardEntryResponse> ranked = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            LeaderboardEntryResponse e = entries.get(i);
            ranked.add(new LeaderboardEntryResponse(
                    i + 1,
                    e.playerId(),
                    e.ign(),
                    e.role(),
                    e.photo(),
                    e.teamId(),
                    e.team(),
                    e.teamTag(),
                    e.gamesPlayed(),
                    e.kills(),
                    e.deaths(),
                    e.assists(),
                    e.kda()
            ));
        }
        return ranked;
    }

    private void recalculateLeagueStandings(League league) {
        List<Team> approvedTeams = registrationRepository
                .findByLeagueIdAndStatusOrderBySubmittedAtAsc(league.getId(), RegistrationStatus.APPROVED)
                .stream()
                .map(TeamRegistration::getTeam)
                .toList();

        Map<Long, TeamRecord> records = new HashMap<>();
        for (Team team : approvedTeams) {
            records.put(team.getId(), new TeamRecord(team));
        }

        List<MatchSeries> leagueMatches = matchRepository.findByLeagueIdOrderByScheduledAtAsc(league.getId());
        for (MatchSeries m : leagueMatches) {
            if (m.getStatus() != MatchStatus.COMPLETED || m.getHomeScore() == null || m.getAwayScore() == null) {
                continue;
            }
            TeamRecord homeRec = records.computeIfAbsent(m.getHomeTeam().getId(), id -> new TeamRecord(m.getHomeTeam()));
            TeamRecord awayRec = records.computeIfAbsent(m.getAwayTeam().getId(), id -> new TeamRecord(m.getAwayTeam()));

            homeRec.played += 1;
            awayRec.played += 1;

            if (m.getHomeScore() > m.getAwayScore()) {
                homeRec.wins += 1;
                homeRec.points += POINTS_PER_WIN;
                awayRec.losses += 1;
            } else {
                awayRec.wins += 1;
                awayRec.points += POINTS_PER_WIN;
                homeRec.losses += 1;
            }
        }

        for (TeamRecord rec : records.values()) {
            Standing standing = standingRepository
                    .findByLeagueIdAndTeamId(league.getId(), rec.team.getId())
                    .orElseGet(Standing::new);
            standing.setLeague(league);
            standing.setTeam(rec.team);
            standing.setMatchesPlayed(rec.played);
            standing.setWins(rec.wins);
            standing.setLosses(rec.losses);
            standing.setPoints(rec.points);
            double winRate = rec.played == 0
                    ? 0.0
                    : Math.round((rec.wins * 1000.0) / rec.played) / 10.0;
            standing.setWinRate(winRate);
            standingRepository.save(standing);
        }
    }

    private void saveProvisionalStats(MatchSeries match, Long teamId, String statsJson) {
        List<PlayerStatInput> inputs;
        try {
            inputs = objectMapper.readValue(statsJson, new TypeReference<List<PlayerStatInput>>() {});
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid player K/D/A stats payload.");
        }

        Map<Long, Player> rosterMap = new HashMap<>();
        for (Player p : playerRepository.findByTeamIdOrderByCreatedAtAsc(teamId)) {
            rosterMap.put(p.getId(), p);
        }

        for (PlayerStatInput item : inputs) {
            if (item.playerId() == null) continue;
            Player player = rosterMap.get(item.playerId());
            if (player == null) continue;
            if (item.k() == null && item.d() == null && item.a() == null) continue;

            int k = nonNegative(item.k());
            int d = nonNegative(item.d());
            int a = nonNegative(item.a());

            PlayerMatchStat stat = statRepository
                    .findByMatchIdAndPlayerId(match.getId(), player.getId())
                    .orElseGet(PlayerMatchStat::new);
            stat.setMatch(match);
            stat.setPlayer(player);
            stat.setKills(k);
            stat.setDeaths(d);
            stat.setAssists(a);
            stat.setOfficial(false);
            statRepository.save(stat);
        }
    }

    private void saveOfficialPlayerStats(MatchSeries match, List<PlayerStatInput> inputs) {
        if (inputs == null || inputs.isEmpty()) {
            return;
        }

        Map<Long, Player> playersById = new HashMap<>();
        Map<String, Player> playersByIgn = new HashMap<>();

        for (Player p : playerRepository.findByTeamIdOrderByCreatedAtAsc(match.getHomeTeam().getId())) {
            playersById.put(p.getId(), p);
            playersByIgn.put(p.getIgn().toLowerCase(), p);
        }
        for (Player p : playerRepository.findByTeamIdOrderByCreatedAtAsc(match.getAwayTeam().getId())) {
            playersById.put(p.getId(), p);
            playersByIgn.put(p.getIgn().toLowerCase(), p);
        }

        for (PlayerStatInput item : inputs) {
            Player player = null;
            if (item.playerId() != null) {
                player = playersById.get(item.playerId());
            } else if (item.ign() != null) {
                player = playersByIgn.get(item.ign().trim().toLowerCase());
            }
            if (player == null) continue;

            int k = nonNegative(item.k());
            int d = nonNegative(item.d());
            int a = nonNegative(item.a());

            PlayerMatchStat stat = statRepository
                    .findByMatchIdAndPlayerId(match.getId(), player.getId())
                    .orElseGet(PlayerMatchStat::new);
            stat.setMatch(match);
            stat.setPlayer(player);
            stat.setKills(k);
            stat.setDeaths(d);
            stat.setAssists(a);
            stat.setOfficial(true);
            statRepository.save(stat);
        }
    }

    private void appendTeamPlayers(
            List<PendingResultResponse.PlayerKdaDto> target,
            Team team,
            Map<Long, PlayerMatchStat> existingStats) {
        for (Player p : playerRepository.findByTeamIdOrderByCreatedAtAsc(team.getId())) {
            PlayerMatchStat s = existingStats.get(p.getId());
            target.add(new PendingResultResponse.PlayerKdaDto(
                    p.getId(),
                    p.getIgn(),
                    team.getTag(),
                    s != null ? s.getKills() : 0,
                    s != null ? s.getDeaths() : 0,
                    s != null ? s.getAssists() : 0
            ));
        }
    }

    private void validateSeriesScore(String format, int homeScore, int awayScore) {
        int winsNeeded = switch (format.toUpperCase()) {
            case "BO1" -> 1;
            case "BO5" -> 3;
            default -> 2;
        };

        if (homeScore < 0 || awayScore < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Scores cannot be negative.");
        }
        if (homeScore == awayScore) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A match series cannot end in a tie.");
        }
        int winnerScore = Math.max(homeScore, awayScore);
        int loserScore = Math.min(homeScore, awayScore);
        if (winnerScore != winsNeeded || loserScore >= winsNeeded) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Invalid " + format + " score. Winner must reach " + winsNeeded + " game win(s) and opponent must have fewer.");
        }
    }

    private int maxGamesForFormat(String format) {
        return switch (format.toUpperCase()) {
            case "BO1" -> 1;
            case "BO5" -> 5;
            default -> 3;
        };
    }

    private int nonNegative(Integer value) {
        if (value == null) return 0;
        if (value < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Player K/D/A values cannot be negative.");
        }
        return value;
    }

    private void notifyOrganizerOfProof(MatchSeries match, User manager, int gameNo) {
        if (match.getLeague().getOrganizerId() == null) return;
        userRepository.findById(match.getLeague().getOrganizerId()).ifPresent(organizer -> {
            String matchup = match.getHomeTeam().getName() + " vs " + match.getAwayTeam().getName();
            mailService.sendEmail(
                    organizer.getEmail(),
                    "LeagueLine — Result Proof Submitted: " + matchup,
                    "Hi " + organizer.getFullName() + ",\n\n"
                    + manager.getFullName() + " submitted Game " + gameNo + " result proof for "
                    + matchup + " in " + match.getLeague().getName() + ".\n\n"
                    + "Open Result Verification in LeagueLine to inspect the screenshot and publish official scores.\n"
            );
        });
    }

    private void notifyManagersOfPublication(MatchSeries match) {
        String matchup = match.getHomeTeam().getName() + " " + match.getHomeScore()
                + " - " + match.getAwayScore() + " " + match.getAwayTeam().getName();
        String subject = "LeagueLine — Official Result Published: " + matchup;

        for (User manager : List.of(match.getHomeTeam().getManager(), match.getAwayTeam().getManager())) {
            mailService.sendEmail(
                    manager.getEmail(),
                    subject,
                    "Hi " + manager.getFullName() + ",\n\n"
                    + "The official result for " + match.getLeague().getName() + " has been verified and published:\n\n"
                    + matchup + " (" + match.getSeriesFormat() + ")\n\n"
                    + "League standings and player K/D/A leaderboards have been updated on the LeagueLine Public Hub.\n"
            );
        }
    }

    private User findUser(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User account not found."));
    }

    private static class TeamRecord {
        final Team team;
        int played = 0;
        int wins = 0;
        int losses = 0;
        int points = 0;

        TeamRecord(Team team) {
            this.team = team;
        }
    }

    private static class PlayerAccumulator {
        final Player player;
        int gamesPlayed = 0;
        int kills = 0;
        int deaths = 0;
        int assists = 0;

        PlayerAccumulator(Player player) {
            this.player = player;
        }
    }
}