package com.placementpulse.tracker.controller;

import com.placementpulse.tracker.model.JobPost;
import com.placementpulse.tracker.service.JobAggregatorService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
public class JobPostController {

    private final JobAggregatorService jobAggregatorService;

    @GetMapping
    public ResponseEntity<Page<JobPost>> getJobs(
            @RequestParam(value = "q", required = false) String keyword,
            @RequestParam(value = "location", required = false) String location,
            @RequestParam(value = "platform", required = false) String platform,
            @RequestParam(value = "role", required = false) String role,
            @RequestParam(value = "jobType", required = false) String jobType,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {
        
        // Sort by postedDate desc, then id desc to show newest first
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Order.desc("postedDate"), Sort.Order.desc("id")));
        Page<JobPost> jobs = jobAggregatorService.getJobs(keyword, location, platform, role, jobType, pageable);
        return ResponseEntity.ok(jobs);
    }

    @PostMapping("/sync")
    public ResponseEntity<?> syncJobs(
            @RequestParam(value = "q", defaultValue = "developer") String keyword,
            @RequestParam(value = "limit", defaultValue = "15") int limit) {
        
        try {
            jobAggregatorService.syncJobs(keyword, limit);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Job listings aggregated and synchronized successfully."
            ));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "error", "Failed to sync jobs: " + e.getMessage()
            ));
        }
    }
}
