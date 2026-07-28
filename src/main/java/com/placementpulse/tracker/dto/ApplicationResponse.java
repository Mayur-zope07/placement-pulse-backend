package com.placementpulse.tracker.dto;

import com.placementpulse.tracker.model.ApplicationSource;
import com.placementpulse.tracker.model.ApplicationStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ApplicationResponse(
    Long id,
    Long companyId,
    String companyName,
    String companyDomain,
    String role,
    ApplicationSource source,
    LocalDate appliedDate,
    ApplicationStatus currentStatus,
    LocalDateTime lastUpdated
) {}
