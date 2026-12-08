package com.leagueline;

import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void registerLoginAndFetchCurrentUser_succeedsWithValidJwt() throws Exception {
        String email = "organizer-" + UUID.randomUUID() + "@leagueline.test";

        Map<String, Object> registerPayload = Map.of(
                "fullName", "Test Organizer",
                "email", email,
                "password", "StrongPass1",
                "role", "ORGANIZER"
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerPayload)))
                .andExpect(status().isCreated());

        Map<String, Object> loginPayload = Map.of(
                "email", email,
                "password", "StrongPass1"
        );

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginPayload)))
                .andExpect(status().isOk())
                .andReturn();

        String token = extractToken(loginResult.getResponse().getContentAsString());
        assertNotNull(token);
        assertFalse(token.isBlank());

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("ORGANIZER"));
    }

    @Test
    void register_withInvalidEmailAndWeakPassword_returns400FieldErrors() throws Exception {
        Map<String, Object> badPayload = Map.of(
                "fullName", "A",
                "email", "not-an-email",
                "password", "weak",
                "role", "FAN"
        );

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badPayload)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists())
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertFalse(body.contains("Exception"));
    }

    @Test
    void login_withWrongPassword_returns401Unauthorized() throws Exception {
        String email = "wrongpass-" + UUID.randomUUID() + "@leagueline.test";

        Map<String, Object> registerPayload = Map.of(
                "fullName", "Test Fan",
                "email", email,
                "password", "ValidPass1",
                "role", "FAN"
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerPayload)))
                .andExpect(status().isCreated());

        Map<String, Object> badLogin = Map.of(
                "email", email,
                "password", "WrongPass9"
        );

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badLogin)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void meEndpoint_withoutJwtToken_isRejected() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    private String extractToken(String responseBody) throws Exception {
        JsonNode root = objectMapper.readTree(responseBody);
        if (root.hasNonNull("token")) {
            return root.get("token").asText();
        }
        if (root.hasNonNull("accessToken")) {
            return root.get("accessToken").asText();
        }
        throw new IllegalStateException("No JWT token field found in auth response: " + responseBody);
    }
}