package com.placementpulse.tracker.dto;

import com.placementpulse.tracker.model.ApplicationStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record StatusEventResponse(
    Long id,
    ApplicationStatus status,
    LocalDateTime detectedAt,
    String sourceEmailSubject,
    BigDecimal confidenceScore
) {}
