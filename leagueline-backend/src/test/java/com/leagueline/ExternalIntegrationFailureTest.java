package com.leagueline;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.leagueline.exception.ApiException;
import com.leagueline.service.CloudinaryClient;
import com.leagueline.service.GoogleOAuthClient;

class ExternalIntegrationFailureTest {

    @Test
    void googleOAuthClient_whenExternalServiceUnreachable_throwsGracefulApiException() {
        GoogleOAuthClient client = new GoogleOAuthClient("http://127.0.0.1:1/tokeninfo", 1000, 1000);

        ApiException ex = assertThrows(ApiException.class, () -> client.verifyIdToken("dummy-google-token"));
        assertTrue(ex.getMessage().contains("temporarily unavailable"));
    }

    @Test
    void cloudinaryClient_whenExternalServiceUnreachable_throwsGracefulApiException() {
        CloudinaryClient client = new CloudinaryClient(
                "test-cloud",
                "test-key",
                "test-secret",
                "leagueline-test",
                "http://127.0.0.1:1",
                1000,
                1000
        );

        byte[] sampleImage = "fake-png-bytes".getBytes(StandardCharsets.UTF_8);
        ApiException ex = assertThrows(ApiException.class, () -> client.uploadImage(sampleImage, "banner.png"));
        assertTrue(ex.getMessage().contains("Cloudinary"));
    }
}