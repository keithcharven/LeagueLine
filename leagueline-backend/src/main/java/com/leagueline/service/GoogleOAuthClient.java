package com.leagueline.service;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import com.leagueline.exception.ApiException;

@Component
public class GoogleOAuthClient {

    private static final Logger log = LoggerFactory.getLogger(GoogleOAuthClient.class);

    private final RestClient restClient;
    private final String tokenInfoUrl;

    public GoogleOAuthClient(
            @Value("${app.google.tokeninfo-url:https://oauth2.googleapis.com/tokeninfo}") String tokenInfoUrl,
            @Value("${app.external.connect-timeout-ms:5000}") int connectTimeoutMs,
            @Value("${app.external.read-timeout-ms:10000}") int readTimeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeoutMs);
        factory.setReadTimeout(readTimeoutMs);

        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .build();
        this.tokenInfoUrl = tokenInfoUrl;
    }

    public Map<String, Object> verifyIdToken(String idToken) {
        if (idToken == null || idToken.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Google ID token is required.");
        }

        try {
            Map<String, Object> tokenInfo = restClient.get()
                    .uri(tokenInfoUrl + "?id_token={token}", idToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});

            if (tokenInfo == null || tokenInfo.get("email") == null || tokenInfo.get("sub") == null) {
                log.warn("Google OAuth returned an incomplete token payload.");
                throw new ApiException(HttpStatus.UNAUTHORIZED, "Unable to verify Google account.");
            }
            return tokenInfo;
        } catch (HttpClientErrorException ex) {
            log.warn("Google OAuth rejected token with HTTP {}: {}", ex.getStatusCode().value(), ex.getMessage());
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid or expired Google ID token.");
        } catch (ResourceAccessException ex) {
            log.error("Google OAuth request timed out or network unreachable: {}", ex.getMessage());
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Google Sign-In is temporarily unavailable. Please sign in with your email and password or try again shortly."
            );
        } catch (HttpServerErrorException ex) {
            log.error("Google OAuth server error HTTP {}: {}", ex.getStatusCode().value(), ex.getMessage());
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Google Sign-In is temporarily unavailable. Please try again later."
            );
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Unexpected error while verifying Google OAuth token: {}", ex.getMessage());
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Could not reach Google Sign-In right now. Please try email and password instead."
            );
        }
    }
}