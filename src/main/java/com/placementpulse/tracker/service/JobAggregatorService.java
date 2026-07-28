package com.placementpulse.tracker.service;

import com.placementpulse.tracker.model.JobPost;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface JobAggregatorService {
    void syncJobs(String keyword, int limitPerPlatform);
    Page<JobPost> getJobs(String keyword, String location, String platform, String role, String jobType, Pageable pageable);
}
