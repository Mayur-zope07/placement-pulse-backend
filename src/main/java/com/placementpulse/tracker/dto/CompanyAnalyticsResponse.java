package com.placementpulse.tracker.dto;

public record CompanyAnalyticsResponse(
    Long companyId,
    String companyName,
    String companyDomain,
    long totalApplications,
    double responseRate,
    double avgResponseTimeDays,
    double ghostingRate
) {}
