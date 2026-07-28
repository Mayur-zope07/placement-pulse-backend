package com.placementpulse.tracker.dto;

import com.placementpulse.tracker.model.ApplicationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record ApplicationRequest(
    @NotBlank(message = "Company name is required")
    String companyName,

    @NotBlank(message = "Company domain is required")
    String companyDomain,

    @NotBlank(message = "Role is required")
    String role,

    @NotNull(message = "Applied date is required")
    LocalDate appliedDate,

    @NotNull(message = "Status is required")
    ApplicationStatus status
) {}
