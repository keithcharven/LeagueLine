package com.leagueline.service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.leagueline.dto.PlayerResponse;
import com.leagueline.dto.RegistrationResponse;
import com.leagueline.dto.ReviewRegistrationRequest;
import com.leagueline.dto.TeamResponse;
import com.leagueline.exception.ApiException;
import com.leagueline.model.League;
import com.leagueline.model.LeagueStatus;
import com.leagueline.model.Player;
import com.leagueline.model.RegistrationStatus;
import com.leagueline.model.Team;
import com.leagueline.model.TeamRegistration;
import com.leagueline.model.User;
import com.leagueline.repository.LeagueRepository;
import com.leagueline.repository.PlayerRepository;
import com.leagueline.repository.TeamRegistrationRepository;
import com.leagueline.repository.TeamRepository;
import com.leagueline.repository.UserRepository;

@Service
public class TeamService {

    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final TeamRegistrationRepository registrationRepository;
    private final LeagueRepository leagueRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final NotificationMailService mailService;

    public TeamService(
            TeamRepository teamRepository,
            PlayerRepository playerRepository,
            TeamRegistrationRepository registrationRepository,
            LeagueRepository leagueRepository,
            UserRepository userRepository,
            FileStorageService fileStorageService,
            NotificationMailService mailService) {
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.registrationRepository = registrationRepository;
        this.leagueRepository = leagueRepository;
        this.userRepository = userRepository;
        this.fileStorageService = fileStorageService;
        this.mailService = mailService;
    }

    @Transactional(readOnly = true)
    public TeamResponse getMyTeam(String managerEmail) {
        User manager = findUser(managerEmail);
        return teamRepository.findByManagerUserId(manager.getUserId())
                .map(team -> TeamResponse.from(team, getPlayersForTeam(team.getId())))
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public List<RegistrationResponse> getMyRegistrations(String managerEmail) {
        User manager = findUser(managerEmail);
        Optional<Team> teamOpt = teamRepository.findByManagerUserId(manager.getUserId());
        if (teamOpt.isEmpty()) {
            return List.of();
        }
        Team team = teamOpt.get();
        List<PlayerResponse> players = getPlayersForTeam(team.getId());
        return registrationRepository.findByTeamIdOrderBySubmittedAtDesc(team.getId())
                .stream()
                .map(reg -> RegistrationResponse.from(reg, players))
                .toList();
    }

    @Transactional
    public RegistrationResponse registerTeam(
            String managerEmail,
            String name,
            String tag,
            Long leagueId,
            MultipartFile logo) {

        if (name == null || name.trim().length() < 2 || name.trim().length() > 120) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Team name must be between 2 and 120 characters.");
        }

        if (tag == null || !tag.trim().matches("^[A-Za-z0-9]{2,10}$")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Team tag must be 2 to 10 letters or numbers with no spaces.");
        }

        if (leagueId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please select a league season.");
        }

        User manager = findUser(managerEmail);
        League league = leagueRepository.findById(leagueId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Selected league not found."));

        if (league.getStatus() != LeagueStatus.REGISTRATION_OPEN) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Registration is closed for this league.");
        }

        String normalizedTag = tag.trim().toUpperCase();
        Team team = teamRepository.findByManagerUserId(manager.getUserId()).orElseGet(Team::new);

        Optional<Team> tagOwner = teamRepository.findByTagIgnoreCase(normalizedTag);
        if (tagOwner.isPresent() && (team.getId() == null || !tagOwner.get().getId().equals(team.getId()))) {
            throw new ApiException(HttpStatus.CONFLICT, "Team tag '" + normalizedTag + "' is already taken.");
        }

        team.setManager(manager);
        team.setName(name.trim());
        team.setTag(normalizedTag);

        if (logo != null && !logo.isEmpty()) {
            team.setLogoUrl(fileStorageService.storeImage(logo));
        }

        team = teamRepository.save(team);

        Optional<TeamRegistration> existingOpt = registrationRepository.findByTeamIdAndLeagueId(team.getId(), league.getId());
        TeamRegistration registration;
        if (existingOpt.isPresent()) {
            TeamRegistration existing = existingOpt.get();
            if (existing.getStatus() == RegistrationStatus.PENDING) {
                throw new ApiException(HttpStatus.CONFLICT, "Your team already has a pending registration for this league.");
            }
            if (existing.getStatus() == RegistrationStatus.APPROVED) {
                throw new ApiException(HttpStatus.CONFLICT, "Your team is already approved in this league.");
            }
            existing.setStatus(RegistrationStatus.PENDING);
            existing.setRemarks(null);
            existing.setReviewedBy(null);
            existing.setReviewedAt(null);
            registration = registrationRepository.save(existing);
        } else {
            registration = new TeamRegistration();
            registration.setTeam(team);
            registration.setLeague(league);
            registration.setStatus(RegistrationStatus.PENDING);
            registration = registrationRepository.save(registration);
        }

        return RegistrationResponse.from(registration, getPlayersForTeam(team.getId()));
    }

    @Transactional(readOnly = true)
    public List<PlayerResponse> getMyRoster(String managerEmail) {
        User manager = findUser(managerEmail);
        return teamRepository.findByManagerUserId(manager.getUserId())
                .map(team -> getPlayersForTeam(team.getId()))
                .orElse(List.of());
    }

    @Transactional
    public PlayerResponse addPlayer(
            String managerEmail,
            String ign,
            String realName,
            String role,
            MultipartFile photo) {

        User manager = findUser(managerEmail);
        Team team = teamRepository.findByManagerUserId(manager.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Submit your team registration first before adding players."));

        if (ign == null || ign.trim().length() < 2 || ign.trim().length() > 60) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "In-Game Name must be between 2 and 60 characters.");
        }

        if (realName == null || realName.trim().length() < 2 || realName.trim().length() > 120) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Player real name must be between 2 and 120 characters.");
        }

        if (role == null || role.trim().isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Player role position is required.");
        }

        if (playerRepository.existsByTeamIdAndIgnIgnoreCase(team.getId(), ign.trim())) {
            throw new ApiException(HttpStatus.CONFLICT, "A player with that IGN is already on your roster.");
        }

        Player player = new Player();
        player.setTeam(team);
        player.setIgn(ign.trim());
        player.setRealName(realName.trim());
        player.setRole(role.trim());
        if (photo != null && !photo.isEmpty()) {
            player.setPhotoUrl(fileStorageService.storeImage(photo));
        }

        return PlayerResponse.from(playerRepository.save(player));
    }

    @Transactional
    public void removePlayer(String managerEmail, Long playerId) {
        User manager = findUser(managerEmail);
        Team team = teamRepository.findByManagerUserId(manager.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Team not found."));

        Player player = playerRepository.findById(playerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Player not found."));

        if (!player.getTeam().getId().equals(team.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You are not authorized to remove players from another team.");
        }

        playerRepository.delete(player);
    }

    @Transactional(readOnly = true)
    public List<RegistrationResponse> getOrganizerRegistrations(String statusParam) {
        List<TeamRegistration> regs;
        if (statusParam != null && !statusParam.isBlank() && !statusParam.equalsIgnoreCase("ALL")) {
            RegistrationStatus status;
            try {
                status = RegistrationStatus.valueOf(statusParam.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid registration status filter.");
            }
            regs = registrationRepository.findByStatusOrderBySubmittedAtDesc(status);
        } else {
            regs = registrationRepository.findAllByOrderBySubmittedAtDesc();
        }

        return regs.stream()
                .map(reg -> RegistrationResponse.from(reg, getPlayersForTeam(reg.getTeam().getId())))
                .toList();
    }

    @Transactional
    public RegistrationResponse reviewRegistration(
            String organizerEmail,
            Long registrationId,
            ReviewRegistrationRequest request) {

        if (request.status() != RegistrationStatus.APPROVED && request.status() != RegistrationStatus.REJECTED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Decision must be APPROVED or REJECTED.");
        }

        User organizer = findUser(organizerEmail);
        TeamRegistration registration = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Team registration not found."));

        League league = registration.getLeague();
        if (league.getOrganizerId() != null && !league.getOrganizerId().equals(organizer.getUserId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only review registrations for your own leagues.");
        }

        registration.setStatus(request.status());
        registration.setRemarks(request.remarks() != null && !request.remarks().isBlank() ? request.remarks().trim() : null);
        registration.setReviewedBy(organizer);
        registration.setReviewedAt(Instant.now());
        registration = registrationRepository.save(registration);

        long approvedCount = registrationRepository.countByLeagueIdAndStatus(league.getId(), RegistrationStatus.APPROVED);
        league.setTeams((int) approvedCount);
        leagueRepository.save(league);

        User manager = registration.getTeam().getManager();
        String decisionWord = request.status() == RegistrationStatus.APPROVED ? "APPROVED" : "REJECTED";
        String remarksLine = registration.getRemarks() != null ? "\nOrganizer remarks: " + registration.getRemarks() + "\n" : "\n";

        mailService.sendEmail(
                manager.getEmail(),
                "LeagueLine — Team Registration " + decisionWord + " (" + league.getName() + ")",
                "Hi " + manager.getFullName() + ",\n\n"
                + "Your team \"" + registration.getTeam().getName() + " [" + registration.getTeam().getTag() + "]\" "
                + "registration for " + league.getName() + " (" + league.getSeason() + ") has been " + decisionWord + "."
                + remarksLine
                + "\nSign in to LeagueLine to view your team status and upcoming match schedules.\n"
        );

        return RegistrationResponse.from(registration, getPlayersForTeam(registration.getTeam().getId()));
    }

    @Transactional(readOnly = true)
    public TeamResponse getPublicTeam(Long teamId) {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Team not found."));
        return TeamResponse.from(team, getPlayersForTeam(team.getId()));
    }

    private List<PlayerResponse> getPlayersForTeam(Long teamId) {
        return playerRepository.findByTeamIdOrderByCreatedAtAsc(teamId)
                .stream()
                .map(PlayerResponse::from)
                .toList();
    }

    private User findUser(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User account not found."));
    }
}