package com.placementpulse.tracker.controller;

import com.placementpulse.tracker.dto.ApplicationRequest;
import com.placementpulse.tracker.dto.ApplicationResponse;
import com.placementpulse.tracker.dto.StatusEventResponse;
import com.placementpulse.tracker.model.ApplicationStatus;
import com.placementpulse.tracker.service.ApplicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
public class ApplicationController {

    private final ApplicationService applicationService;

    @GetMapping
    public ResponseEntity<List<ApplicationResponse>> getApplications(
            @RequestParam(value = "status", required = false) ApplicationStatus status,
            @RequestParam(value = "companyId", required = false) Long companyId) {
        return ResponseEntity.ok(applicationService.getApplications(status, companyId));
    }

    @PostMapping
    public ResponseEntity<ApplicationResponse> createApplication(@Valid @RequestBody ApplicationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationService.createApplication(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApplicationResponse> getApplicationById(@PathVariable("id") Long id) {
        try {
            return ResponseEntity.ok(applicationService.getApplicationById(id));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    @GetMapping("/{id}/timeline")
    public ResponseEntity<List<StatusEventResponse>> getApplicationTimeline(@PathVariable("id") Long id) {
        try {
            return ResponseEntity.ok(applicationService.getStatusTimeline(id));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    @PatchMapping("/{id}")
    public ResponseEntity<?> updateStatus(
            @PathVariable("id") Long id,
            @RequestBody Map<String, String> body) {
        String statusStr = body.get("status");
        if (statusStr == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Status is required"));
        }
        try {
            ApplicationStatus newStatus = ApplicationStatus.valueOf(statusStr.toUpperCase());
            ApplicationResponse response = applicationService.updateStatus(id, newStatus);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid status value"));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteApplication(@PathVariable("id") Long id) {
        try {
            applicationService.deleteApplication(id);
            return ResponseEntity.ok(Map.of("message", "Application removed successfully"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        }
    }
}
