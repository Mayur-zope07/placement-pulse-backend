package com.placementpulse.tracker.controller;

import com.placementpulse.tracker.dto.AnalyticsSummaryResponse;
import com.placementpulse.tracker.dto.CompanyAnalyticsResponse;
import com.placementpulse.tracker.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/summary")
    public ResponseEntity<AnalyticsSummaryResponse> getSummary() {
        return ResponseEntity.ok(analyticsService.getSummary());
    }

    @GetMapping("/by-company")
    public ResponseEntity<List<CompanyAnalyticsResponse>> getByCompany() {
        return ResponseEntity.ok(analyticsService.getByCompany());
    }
}
