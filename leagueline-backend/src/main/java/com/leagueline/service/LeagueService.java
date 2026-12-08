package com.leagueline.service;

import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.leagueline.dto.LeagueRequest;
import com.leagueline.dto.LeagueResponse;
import com.leagueline.dto.PageResponse;
import com.leagueline.exception.ApiException;
import com.leagueline.model.League;
import com.leagueline.model.LeagueStatus;
import com.leagueline.model.User;
import com.leagueline.repository.LeagueRepository;
import com.leagueline.repository.UserRepository;

@Service
public class LeagueService {

    private static final Set<String> SUPPORTED_GAMES = Set.of(
            "Mobile Legends: Bang Bang",
            "Valorant",
            "Dota 2"
    );

    private static final Set<String> SUPPORTED_FORMATS = Set.of("BO1", "BO3", "BO5");

    private final LeagueRepository leagueRepository;
    private final UserRepository userRepository;

    public LeagueService(LeagueRepository leagueRepository, UserRepository userRepository) {
        this.leagueRepository = leagueRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<LeagueResponse> getAllLeagues(String game) {
        List<League> leagues = (game != null && !game.isBlank() && !game.equalsIgnoreCase("All"))
                ? leagueRepository.findByGameIgnoreCaseOrderByCreatedAtDesc(game.trim())
                : leagueRepository.findAllByOrderByCreatedAtDesc();
        return leagues.stream().map(LeagueResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<LeagueResponse> getLeaguesPage(String game, int page, int size) {
        return PageResponse.of(getAllLeagues(game), page, size);
    }

    @Transactional(readOnly = true)
    public LeagueResponse getLeagueById(Long id) {
        return LeagueResponse.from(findLeagueEntity(id));
    }

    @Transactional
    public LeagueResponse createLeague(String organizerEmail, LeagueRequest request) {
        User organizer = findOrganizer(organizerEmail);
        validateRequest(request);

        League league = new League();
        league.setOrganizerId(organizer.getUserId());
        applyFields(league, request);
        league.setStatus(LeagueStatus.REGISTRATION_OPEN);
        league.setTeams(0);

        return LeagueResponse.from(leagueRepository.save(league));
    }

    @Transactional
    public LeagueResponse updateLeague(String organizerEmail, Long leagueId, LeagueRequest request) {
        User organizer = findOrganizer(organizerEmail);
        League league = findLeagueEntity(leagueId);
        verifyOwnership(league, organizer);
        validateRequest(request);

        applyFields(league, request);
        return LeagueResponse.from(leagueRepository.save(league));
    }

    @Transactional
    public LeagueResponse updateLeagueStatus(String organizerEmail, Long leagueId, LeagueStatus status) {
        User organizer = findOrganizer(organizerEmail);
        League league = findLeagueEntity(leagueId);
        verifyOwnership(league, organizer);

        league.setStatus(status);
        return LeagueResponse.from(leagueRepository.save(league));
    }

    @Transactional
    public void deleteLeague(String organizerEmail, Long leagueId) {
        User organizer = findOrganizer(organizerEmail);
        League league = findLeagueEntity(leagueId);
        verifyOwnership(league, organizer);

        if (league.getTeams() > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "Cannot delete a league that already has approved teams.");
        }

        leagueRepository.delete(league);
    }

    private League findLeagueEntity(Long id) {
        return leagueRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "League not found."));
    }

    private void applyFields(League league, LeagueRequest request) {
        league.setName(request.name().trim());
        league.setGame(request.game().trim());
        league.setSeason(request.season().trim());
        league.setDescription(cleanOptional(request.description()));
        league.setStartDate(request.startDate());
        league.setEndDate(request.endDate());
        league.setBannerUrl(cleanOptional(request.bannerUrl()));

        String format = request.defaultSeriesFormat() != null && !request.defaultSeriesFormat().isBlank()
                ? request.defaultSeriesFormat().trim().toUpperCase()
                : "BO3";
        if (!SUPPORTED_FORMATS.contains(format)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Series format must be BO1, BO3, or BO5.");
        }
        league.setDefaultSeriesFormat(format);
    }

    private void validateRequest(LeagueRequest request) {
        if (!SUPPORTED_GAMES.contains(request.game().trim())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Supported games are Mobile Legends: Bang Bang, Valorant, and Dota 2.");
        }
        if (request.endDate().isBefore(request.startDate())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "End date cannot be earlier than start date.");
        }
    }

    private void verifyOwnership(League league, User organizer) {
        if (league.getOrganizerId() != null && !league.getOrganizerId().equals(organizer.getUserId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only modify leagues that you created.");
        }
    }

    private User findOrganizer(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Organizer account not found."));
    }

    private String cleanOptional(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}