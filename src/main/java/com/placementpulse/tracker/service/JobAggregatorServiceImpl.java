package com.placementpulse.tracker.service;

import com.placementpulse.tracker.dto.NormalizedJob;
import com.placementpulse.tracker.model.JobPost;
import com.placementpulse.tracker.repository.JobPostRepository;
import com.placementpulse.tracker.service.aggregator.JobClient;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class JobAggregatorServiceImpl implements JobAggregatorService {

    private static final Logger log = LoggerFactory.getLogger(JobAggregatorServiceImpl.class);

    private final List<JobClient> jobClients;
    private final JobPostRepository jobPostRepository;

    @Override
    @Transactional
    public void syncJobs(String keyword, int limitPerPlatform) {
        log.info("Starting job aggregation sync. Found {} clients.", jobClients.size());
        int totalSaved = 0;
        int totalSkippedDuplicates = 0;

        for (JobClient client : jobClients) {
            log.info("Running job aggregator client: {}", client.getPlatformName());
            try {
                List<NormalizedJob> fetched = client.fetchJobs(keyword, limitPerPlatform);
                log.info("Client {} returned {} raw jobs.", client.getPlatformName(), fetched.size());

                for (NormalizedJob nj : fetched) {
                    // 1. Hard Deduplication (Check unique source platform + API unique ID)
                    Optional<JobPost> existing = jobPostRepository.findBySourcePlatformAndApiUniqueId(
                            nj.getSourcePlatform(), nj.getApiUniqueId()
                    );
                    if (existing.isPresent()) {
                        continue; // Already processed this job from this source
                    }

                    // 2. Soft / Cross-platform Deduplication (Same company + title in last 7 days)
                    List<JobPost> recentDuplicates = jobPostRepository.findDuplicates(
                            nj.getCompanyName().trim(),
                            nj.getTitle().trim(),
                            LocalDateTime.now().minusDays(7)
                    );
                    if (!recentDuplicates.isEmpty()) {
                        log.debug("Skipping cross-platform duplicate: {} at {} (already aggregated recently)", 
                                nj.getTitle(), nj.getCompanyName());
                        totalSkippedDuplicates++;
                        continue;
                    }

                    // 3. Normalization (Role classification)
                    String normalizedRole = classifyRole(nj.getTitle());
                    String jobType = nj.getJobType();
                    if (jobType == null || jobType.isEmpty()) {
                        jobType = determineJobType(nj.getTitle());
                    }

                    // 4. Save
                    JobPost post = JobPost.builder()
                            .title(nj.getTitle().trim())
                            .companyName(nj.getCompanyName().trim())
                            .location(nj.getLocation() != null ? nj.getLocation().trim() : "Remote")
                            .description(nj.getDescription())
                            .sourceUrl(nj.getSourceUrl())
                            .sourcePlatform(nj.getSourcePlatform())
                            .apiUniqueId(nj.getApiUniqueId())
                            .salaryRange(nj.getSalaryRange())
                            .postedDate(nj.getPostedDate() != null ? nj.getPostedDate() : LocalDateTime.now())
                            .normalizedRole(normalizedRole)
                            .jobType(jobType)
                            .build();

                    jobPostRepository.save(post);
                    totalSaved++;
                }
            } catch (Exception e) {
                log.error("Error running aggregator for client {}: {}", client.getPlatformName(), e.getMessage(), e);
            }
        }
        log.info("Job sync completed. Saved: {}, Skipped Cross-Platform Duplicates: {}", totalSaved, totalSkippedDuplicates);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<JobPost> getJobs(String keyword, String location, String platform, String role, String jobType, Pageable pageable) {
        // Map empty fields to null to support repository filters
        String q = (keyword == null || keyword.trim().isEmpty()) ? null : keyword.trim();
        String loc = (location == null || location.trim().isEmpty()) ? null : location.trim();
        String plat = (platform == null || platform.trim().isEmpty()) ? null : platform.trim();
        String r = (role == null || role.trim().isEmpty()) ? null : role.trim();
        String jt = (jobType == null || jobType.trim().isEmpty()) ? null : jobType.trim();

        return jobPostRepository.findByFilters(q, loc, plat, r, jt, pageable);
    }

    private String classifyRole(String title) {
        if (title == null) return "Software Engineering";
        String t = title.toLowerCase(Locale.ROOT);

        if (t.contains("frontend") || t.contains("front-end") || t.contains("ui")) {
            return "Frontend Engineering";
        }
        if (t.contains("backend") || t.contains("back-end") || t.contains("java") || t.contains("node") || t.contains("python") || t.contains("go ")) {
            return "Backend Engineering";
        }
        if (t.contains("fullstack") || t.contains("full stack") || t.contains("full-stack")) {
            return "Full Stack Engineering";
        }
        if (t.contains("devops") || t.contains("sre") || t.contains("cloud") || t.contains("infrastructure") || t.contains("kubernetes")) {
            return "DevOps & Cloud";
        }
        if (t.contains("data") || t.contains("analyst") || t.contains("analytics") || t.contains("machine learning") || t.contains("ai ") || t.contains("intelligence")) {
            return "Data Science & Analytics";
        }
        if (t.contains("product manager") || t.contains("product owner") || t.contains("project manager")) {
            return "Product Management";
        }
        if (t.contains("qa") || t.contains("test") || t.contains("quality assurance")) {
            return "QA & Testing";
        }
        if (t.contains("design") || t.contains("ux") || t.contains("ui/ux") || t.contains("graphics")) {
            return "Design & UX";
        }
        if (t.contains("developer") || t.contains("engineer") || t.contains("programmer")) {
            return "Software Engineering";
        }
        return "Other Tech Roles";
    }

    private String determineJobType(String title) {
        if (title == null) return "Full-time";
        String t = title.toLowerCase(Locale.ROOT);
        if (t.contains("intern") || t.contains("internship") || t.contains("trainee") || t.contains("apprentice") || t.contains("co-op")) {
            return "Internship";
        }
        return "Full-time";
    }
}
