package com.leagueline.dto;

import com.leagueline.model.RegistrationStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewRegistrationRequest(
        @NotNull(message = "Review decision status is required.")
        RegistrationStatus status,

        @Size(max = 500, message = "Remarks must be at most 500 characters.")
        String remarks
) {}