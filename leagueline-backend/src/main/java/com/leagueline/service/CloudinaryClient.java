package com.leagueline.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import com.leagueline.exception.ApiException;

@Component
public class CloudinaryClient {

    private static final Logger log = LoggerFactory.getLogger(CloudinaryClient.class);

    private final RestClient restClient;
    private final String cloudName;
    private final String apiKey;
    private final String apiSecret;
    private final String folder;
    private final String baseUrl;

    public CloudinaryClient(
            @Value("${app.cloudinary.cloud-name:}") String cloudName,
            @Value("${app.cloudinary.api-key:}") String apiKey,
            @Value("${app.cloudinary.api-secret:}") String apiSecret,
            @Value("${app.cloudinary.folder:leagueline}") String folder,
            @Value("${app.cloudinary.base-url:https://api.cloudinary.com/v1_1}") String baseUrl,
            @Value("${app.external.connect-timeout-ms:5000}") int connectTimeoutMs,
            @Value("${app.external.read-timeout-ms:10000}") int readTimeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeoutMs);
        factory.setReadTimeout(readTimeoutMs);

        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .build();
        this.cloudName = cloudName == null ? "" : cloudName.trim();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.apiSecret = apiSecret == null ? "" : apiSecret.trim();
        this.folder = folder == null || folder.isBlank() ? "leagueline" : folder.trim();
        this.baseUrl = baseUrl == null ? "https://api.cloudinary.com/v1_1" : baseUrl.trim();
    }

    public boolean isConfigured() {
        return !cloudName.isBlank() && !apiKey.isBlank() && !apiSecret.isBlank();
    }

    public String uploadImage(byte[] fileBytes, String filename) {
        long timestamp = Instant.now().getEpochSecond();
        String toSign = "folder=" + folder + "&timestamp=" + timestamp + apiSecret;
        String signature = sha1Hex(toSign);

        ByteArrayResource fileResource = new ByteArrayResource(fileBytes) {
            @Override
            public String getFilename() {
                return filename;
            }
        };

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", fileResource);
        body.add("api_key", apiKey);
        body.add("timestamp", String.valueOf(timestamp));
        body.add("folder", folder);
        body.add("signature", signature);

        String uploadUrl = baseUrl + "/" + cloudName + "/image/upload";

        try {
            Map<String, Object> response = restClient.post()
                    .uri(uploadUrl)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});

            if (response == null || response.get("secure_url") == null) {
                log.error("Cloudinary upload response missing secure_url for file {}", filename);
                throw new ApiException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Image storage returned an unexpected response. Please try uploading again."
                );
            }

            String secureUrl = String.valueOf(response.get("secure_url"));
            log.info("Uploaded image {} to Cloudinary successfully.", filename);
            return secureUrl;
        } catch (ResourceAccessException ex) {
            log.error("Cloudinary upload timed out or network unreachable for {}: {}", filename, ex.getMessage());
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Image upload service (Cloudinary) timed out. Please try again in a moment."
            );
        } catch (HttpClientErrorException ex) {
            log.error("Cloudinary rejected upload for {} with HTTP {}: {}", filename, ex.getStatusCode().value(), ex.getResponseBodyAsString());
            throw new ApiException(
                    HttpStatus.BAD_GATEWAY,
                    "Image upload was rejected by cloud storage. Check your file or Cloudinary credentials."
            );
        } catch (HttpServerErrorException ex) {
            log.error("Cloudinary server error HTTP {} while uploading {}: {}", ex.getStatusCode().value(), filename, ex.getMessage());
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Image upload service (Cloudinary) is temporarily unavailable. Please try again later."
            );
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Unexpected error uploading {} to Cloudinary: {}", filename, ex.getMessage());
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Unable to upload image right now. Please try again later."
            );
        }
    }

    private String sha1Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-1 algorithm unavailable", ex);
        }
    }
}