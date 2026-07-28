package com.placementpulse.tracker.dto;

public record LoginResponse(
    String token,
    Long id,
    String name,
    String email
) {}
