package com.placementpulse.tracker.dto;

public record AnalyticsSummaryResponse(
    long totalApplications,
    double responseRate,        // fraction, e.g., 0.45 for 45%
    double avgResponseTimeDays,  // in days
    double ghostingRate         // fraction, e.g., 0.15 for 15%
) {}
