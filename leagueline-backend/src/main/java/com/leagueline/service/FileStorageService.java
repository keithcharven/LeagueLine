package com.leagueline.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.leagueline.exception.ApiException;

@Service
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);
    private static final long MAX_FILE_BYTES = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED_TYPES = Set.of(
            "image/png",
            "image/jpeg",
            "image/jpg",
            "image/webp"
    );

    private final Path uploadDir = Paths.get("uploads").toAbsolutePath().normalize();
    private final CloudinaryClient cloudinaryClient;

    public FileStorageService(CloudinaryClient cloudinaryClient) {
        this.cloudinaryClient = cloudinaryClient;
    }

    public String storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only PNG, JPG, and WEBP images are allowed.");
        }

        if (file.getSize() > MAX_FILE_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Image size must not exceed 5MB.");
        }

        String ext = switch (contentType.toLowerCase()) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> ".jpg";
        };
        String filename = UUID.randomUUID() + ext;

        if (cloudinaryClient.isConfigured()) {
            try {
                return cloudinaryClient.uploadImage(file.getBytes(), filename);
            } catch (IOException ex) {
                log.error("Failed to read uploaded image bytes for {}: {}", filename, ex.getMessage());
                throw new ApiException(HttpStatus.BAD_REQUEST, "Unable to read the uploaded image file.");
            }
        }

        log.warn("Cloudinary env vars not configured; falling back to local uploads/ storage for {}.", filename);
        try {
            Files.createDirectories(uploadDir);
            Path target = uploadDir.resolve(filename).normalize();
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

            return ServletUriComponentsBuilder.fromCurrentContextPath()
                    .path("/api/uploads/")
                    .path(filename)
                    .toUriString();
        } catch (IOException ex) {
            log.error("Failed to store local fallback image {}: {}", filename, ex.getMessage());
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store uploaded image.");
        }
    }
}