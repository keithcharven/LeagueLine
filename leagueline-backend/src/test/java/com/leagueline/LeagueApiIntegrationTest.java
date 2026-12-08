package com.leagueline;

import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertFalse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.leagueline.repository.LeagueRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LeagueApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private LeagueRepository leagueRepository;

    @BeforeEach
    void clearLeagues() {
        leagueRepository.deleteAll();
    }

    @Test
    void healthEndpoint_returnsUp() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("LeagueLine API"));
    }

    @Test
    void organizer_fullLeagueCrudLifecycle_returnsDtoResponses() throws Exception {
        String organizerToken = registerAndGetToken("ORGANIZER");

        Map<String, Object> createBody = Map.of(
                "name", "Cebu Valorant Open",
                "game", "Valorant",
                "season", "Season 1",
                "description", "Regional collegiate Valorant circuit",
                "defaultSeriesFormat", "BO3",
                "startDate", "2026-12-15",
                "endDate", "2026-12-30"
        );

        MvcResult createResult = mockMvc.perform(post("/api/organizer/leagues")
                        .header("Authorization", "Bearer " + organizerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createBody)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Cebu Valorant Open"))
                .andExpect(jsonPath("$.status").value("REGISTRATION_OPEN"))
                .andExpect(jsonPath("$.defaultSeriesFormat").value("BO3"))
                .andReturn();

        long leagueId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .get("id").asLong();

        mockMvc.perform(get("/api/leagues/" + leagueId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Cebu Valorant Open"));

        Map<String, Object> updateBody = Map.of(
                "name", "Cebu Valorant Championship",
                "game", "Valorant",
                "season", "Season 1 Finals",
                "description", "Updated finals description",
                "defaultSeriesFormat", "BO5",
                "startDate", "2026-12-15",
                "endDate", "2026-12-31"
        );

        mockMvc.perform(put("/api/organizer/leagues/" + leagueId)
                        .header("Authorization", "Bearer " + organizerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateBody)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Cebu Valorant Championship"))
                .andExpect(jsonPath("$.defaultSeriesFormat").value("BO5"));

        mockMvc.perform(delete("/api/organizer/leagues/" + leagueId)
                        .header("Authorization", "Bearer " + organizerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("League deleted successfully."));

        mockMvc.perform(get("/api/leagues/" + leagueId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void fanRole_attemptingToCreateLeague_returns403Forbidden() throws Exception {
        String fanToken = registerAndGetToken("FAN");

        Map<String, Object> createBody = Map.of(
                "name", "Unauthorized Fan Cup",
                "game", "Dota 2",
                "season", "Season 1",
                "defaultSeriesFormat", "BO3",
                "startDate", "2026-12-15",
                "endDate", "2026-12-20"
        );

        mockMvc.perform(post("/api/organizer/leagues")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createBody)))
                .andExpect(status().isForbidden());
    }

    @Test
    void createLeague_withUnsupportedGameOrInvalidDates_returns400() throws Exception {
        String organizerToken = registerAndGetToken("ORGANIZER");

        Map<String, Object> unsupportedGame = Map.of(
                "name", "Unsupported Game League",
                "game", "Chess 960",
                "season", "Season 1",
                "defaultSeriesFormat", "BO3",
                "startDate", "2026-12-15",
                "endDate", "2026-12-20"
        );

        mockMvc.perform(post("/api/organizer/leagues")
                        .header("Authorization", "Bearer " + organizerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(unsupportedGame)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        Map<String, Object> invalidDates = Map.of(
                "name", "Backwards Date League",
                "game", "Dota 2",
                "season", "Season 1",
                "defaultSeriesFormat", "BO3",
                "startDate", "2026-12-25",
                "endDate", "2026-12-20"
        );

        mockMvc.perform(post("/api/organizer/leagues")
                        .header("Authorization", "Bearer " + organizerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidDates)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("End date cannot be earlier than start date."));
    }

    @Test
    void getLeagues_withPaginationParameters_returnsStructuredPageResponse() throws Exception {
        String organizerToken = registerAndGetToken("ORGANIZER");

        for (int i = 1; i <= 3; i++) {
            Map<String, Object> body = Map.of(
                    "name", "MLBB Cup " + i,
                    "game", "Mobile Legends: Bang Bang",
                    "season", "Season " + i,
                    "defaultSeriesFormat", "BO3",
                    "startDate", "2026-12-15",
                    "endDate", "2026-12-28"
            );

            mockMvc.perform(post("/api/organizer/leagues")
                            .header("Authorization", "Bearer " + organizerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(body)))
                    .andExpect(status().isCreated());
        }

        mockMvc.perform(get("/api/leagues")
                        .param("page", "0")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.hasNext").value(true))
                .andExpect(jsonPath("$.hasPrevious").value(false));
    }

    @Test
    void getMissingLeague_returns404JsonWithoutStackTrace() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/leagues/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("League not found."))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertFalse(body.contains("trace"));
        assertFalse(body.contains("ApiException"));
    }

    @Test
    void differentOrganizer_cannotUpdateOrDeleteAnotherOrganizersLeague_returns403() throws Exception {
        String organizerAToken = registerAndGetToken("ORGANIZER");
        String organizerBToken = registerAndGetToken("ORGANIZER");

        Map<String, Object> createBody = Map.of(
                "name", "Organizer A Exclusive Cup",
                "game", "Valorant",
                "season", "Season 1",
                "defaultSeriesFormat", "BO3",
                "startDate", "2026-12-15",
                "endDate", "2026-12-25"
        );

        MvcResult createResult = mockMvc.perform(post("/api/organizer/leagues")
                        .header("Authorization", "Bearer " + organizerAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createBody)))
                .andExpect(status().isCreated())
                .andReturn();

        long leagueId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .get("id").asLong();

        Map<String, Object> tamperBody = Map.of(
                "name", "Hijacked League Name",
                "game", "Valorant",
                "season", "Season 1",
                "defaultSeriesFormat", "BO3",
                "startDate", "2026-12-15",
                "endDate", "2026-12-25"
        );

        mockMvc.perform(put("/api/organizer/leagues/" + leagueId)
                        .header("Authorization", "Bearer " + organizerBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(tamperBody)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("You can only modify leagues that you created."));

        mockMvc.perform(delete("/api/organizer/leagues/" + leagueId)
                        .header("Authorization", "Bearer " + organizerBToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("You can only modify leagues that you created."));
    }

    private String registerAndGetToken(String role) throws Exception {
        String email = role.toLowerCase() + "-" + UUID.randomUUID() + "@leagueline.test";

        Map<String, Object> payload = Map.of(
                "fullName", "Test " + role,
                "email", email,
                "password", "StrongPass1",
                "role", role
        );

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        if (root.hasNonNull("token")) {
            return root.get("token").asText();
        }
        if (root.hasNonNull("accessToken")) {
            return root.get("accessToken").asText();
        }
        throw new IllegalStateException("No JWT token field found in auth response: " + root);
    }
}