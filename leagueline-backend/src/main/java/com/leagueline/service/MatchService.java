package com.leagueline.service;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.leagueline.dto.CreateMatchRequest;
import com.leagueline.dto.MatchResponse;
import com.leagueline.dto.RescheduleMatchRequest;
import com.leagueline.exception.ApiException;
import com.leagueline.model.League;
import com.leagueline.model.MatchSeries;
import com.leagueline.model.MatchStatus;
import com.leagueline.model.RegistrationStatus;
import com.leagueline.model.Team;
import com.leagueline.model.TeamRegistration;
import com.leagueline.model.User;
import com.leagueline.repository.LeagueRepository;
import com.leagueline.repository.MatchSeriesRepository;
import com.leagueline.repository.TeamRegistrationRepository;
import com.leagueline.repository.TeamRepository;
import com.leagueline.repository.UserRepository;

@Service
public class MatchService {

    public record ApprovedTeamOption(Long id, String name, String tag, String logo) {}

    private static final Set<String> SUPPORTED_FORMATS = Set.of("BO1", "BO3", "BO5");
    private static final DateTimeFormatter EMAIL_DATE_FMT = DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' hh:mm a");

    private final MatchSeriesRepository matchRepository;
    private final LeagueRepository leagueRepository;
    private final TeamRepository teamRepository;
    private final TeamRegistrationRepository registrationRepository;
    private final UserRepository userRepository;
    private final NotificationMailService mailService;

    public MatchService(
            MatchSeriesRepository matchRepository,
            LeagueRepository leagueRepository,
            TeamRepository teamRepository,
            TeamRegistrationRepository registrationRepository,
            UserRepository userRepository,
            NotificationMailService mailService) {
        this.matchRepository = matchRepository;
        this.leagueRepository = leagueRepository;
        this.teamRepository = teamRepository;
        this.registrationRepository = registrationRepository;
        this.userRepository = userRepository;
        this.mailService = mailService;
    }

    @Transactional(readOnly = true)
    public List<ApprovedTeamOption> getApprovedTeamsForLeague(Long leagueId) {
        return registrationRepository
                .findByLeagueIdAndStatusOrderBySubmittedAtAsc(leagueId, RegistrationStatus.APPROVED)
                .stream()
                .map(TeamRegistration::getTeam)
                .map(t -> new ApprovedTeamOption(
                        t.getId(),
                        t.getName(),
                        t.getTag(),
                        t.getLogoUrl() != null ? t.getLogoUrl() : ""
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MatchResponse> getOrganizerMatches(Long leagueId) {
        List<MatchSeries> list = leagueId != null
                ? matchRepository.findByLeagueIdOrderByScheduledAtAsc(leagueId)
                : matchRepository.findAllByOrderByScheduledAtAsc();
        return list.stream().map(MatchResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<MatchResponse> getLeagueMatches(Long leagueId) {
        return matchRepository.findByLeagueIdOrderByScheduledAtAsc(leagueId)
                .stream()
                .map(MatchResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MatchResponse> getManagerMatches(String managerEmail) {
        User manager = findUser(managerEmail);
        return teamRepository.findByManagerUserId(manager.getUserId())
                .map(team -> matchRepository
                        .findByHomeTeamIdOrAwayTeamIdOrderByScheduledAtAsc(team.getId(), team.getId())
                        .stream()
                        .map(MatchResponse::from)
                        .toList())
                .orElse(List.of());
    }

    @Transactional
    public MatchResponse scheduleMatch(String organizerEmail, CreateMatchRequest request) {
        User organizer = findUser(organizerEmail);
        League league = leagueRepository.findById(request.leagueId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "League not found."));

        verifyOwnership(league, organizer);

        if (request.homeTeamId().equals(request.awayTeamId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Home team and away team must be different.");
        }

        String format = normalizeFormat(request.seriesFormat());

        Team homeTeam = verifyApprovedTeamInLeague(request.homeTeamId(), league.getId());
        Team awayTeam = verifyApprovedTeamInLeague(request.awayTeamId(), league.getId());

        MatchSeries match = new MatchSeries();
        match.setLeague(league);
        match.setHomeTeam(homeTeam);
        match.setAwayTeam(awayTeam);
        match.setScheduledAt(request.scheduledAt());
        match.setSeriesFormat(format);
        match.setStatus(MatchStatus.SCHEDULED);

        match = matchRepository.save(match);
        notifyBothManagers(match, false);

        return MatchResponse.from(match);
    }

    @Transactional
    public MatchResponse rescheduleMatch(String organizerEmail, Long matchId, RescheduleMatchRequest request) {
        User organizer = findUser(organizerEmail);
        MatchSeries match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match series not found."));

        verifyOwnership(match.getLeague(), organizer);

        if (match.getStatus() == MatchStatus.COMPLETED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Completed matches cannot be rescheduled.");
        }

        match.setScheduledAt(request.scheduledAt());
        if (request.seriesFormat() != null && !request.seriesFormat().isBlank()) {
            match.setSeriesFormat(normalizeFormat(request.seriesFormat()));
        }

        match = matchRepository.save(match);
        notifyBothManagers(match, true);

        return MatchResponse.from(match);
    }

    @Transactional
    public void deleteMatch(String organizerEmail, Long matchId) {
        User organizer = findUser(organizerEmail);
        MatchSeries match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match series not found."));

        verifyOwnership(match.getLeague(), organizer);

        if (match.getStatus() != MatchStatus.SCHEDULED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only scheduled matches without submitted results can be deleted.");
        }

        matchRepository.delete(match);
    }

    private Team verifyApprovedTeamInLeague(Long teamId, Long leagueId) {
        TeamRegistration reg = registrationRepository.findByTeamIdAndLeagueId(teamId, leagueId)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Both teams must be registered in this league."));

        if (reg.getStatus() != RegistrationStatus.APPROVED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only APPROVED teams can be scheduled for matches.");
        }

        return reg.getTeam();
    }

    private void notifyBothManagers(MatchSeries match, boolean isReschedule) {
        String action = isReschedule ? "Rescheduled" : "Scheduled";
        String formattedTime = match.getScheduledAt().format(EMAIL_DATE_FMT);
        String matchup = match.getHomeTeam().getName() + " [" + match.getHomeTeam().getTag() + "] vs "
                + match.getAwayTeam().getName() + " [" + match.getAwayTeam().getTag() + "]";

        String subject = "LeagueLine — Match " + action + ": " + matchup;

        sendMatchEmail(match.getHomeTeam().getManager(), match, matchup, formattedTime, action, subject);
        sendMatchEmail(match.getAwayTeam().getManager(), match, matchup, formattedTime, action, subject);
    }

    private void sendMatchEmail(
            User manager,
            MatchSeries match,
            String matchup,
            String formattedTime,
            String action,
            String subject) {
        String body = "Hi " + manager.getFullName() + ",\n\n"
                + "A match series in " + match.getLeague().getName() + " (" + match.getLeague().getSeason() + ") "
                + "has been " + action.toLowerCase() + ".\n\n"
                + "Matchup: " + matchup + "\n"
                + "Format: " + match.getSeriesFormat() + "\n"
                + "Schedule: " + formattedTime + "\n\n"
                + "Sign in to LeagueLine to view your Match Center and submit post-match result proof.\n";

        mailService.sendEmail(manager.getEmail(), subject, body);
    }

    private String normalizeFormat(String format) {
        String upper = format.trim().toUpperCase();
        if (!SUPPORTED_FORMATS.contains(upper)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Series format must be BO1, BO3, or BO5.");
        }
        return upper;
    }

    private void verifyOwnership(League league, User organizer) {
        if (league.getOrganizerId() != null && !league.getOrganizerId().equals(organizer.getUserId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only manage matches for your own leagues.");
        }
    }

    private User findUser(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User account not found."));
    }
}