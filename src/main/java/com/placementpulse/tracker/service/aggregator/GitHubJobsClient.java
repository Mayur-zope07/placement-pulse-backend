package com.placementpulse.tracker.service.aggregator;

import com.placementpulse.tracker.dto.NormalizedJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class GitHubJobsClient implements JobClient {

    private static final Logger log = LoggerFactory.getLogger(GitHubJobsClient.class);

    @Override
    public List<NormalizedJob> fetchJobs(String keyword, int limit) {
        log.info("Fetching jobs from GitHub Jobs-style feed with keyword: {}", keyword);
        // We simulate a raw developers-first GitHub job feed
        List<NormalizedJob> allMocks = getSampleGitHubJobs();
        List<NormalizedJob> filtered = new ArrayList<>();
        int count = 0;

        for (NormalizedJob job : allMocks) {
            if (count >= limit) break;

            if (keyword != null && !keyword.isEmpty()) {
                String k = keyword.toLowerCase();
                if (!job.getTitle().toLowerCase().contains(k) &&
                    !job.getCompanyName().toLowerCase().contains(k) &&
                    !job.getDescription().toLowerCase().contains(k)) {
                    continue;
                }
            }
            filtered.add(job);
            count++;
        }
        return filtered;
    }

    @Override
    public String getPlatformName() {
        return "GitHub Jobs";
    }

    private List<NormalizedJob> getSampleGitHubJobs() {
        List<NormalizedJob> jobs = new ArrayList<>();
        
        jobs.add(NormalizedJob.builder()
                .title("Staff Systems Engineer (Go/Kubernetes)")
                .companyName("GitHub, Inc.")
                .location("San Francisco, CA (Remote)")
                .description("Work on the developer platform infrastructure. Optimize package registries and repository storage solutions. Experience with Go, Linux internals, and containerization required.")
                .sourceUrl("https://github.com/careers")
                .sourcePlatform(getPlatformName())
                .apiUniqueId("git-job-1")
                .salaryRange("$170,000 - $220,000")
                .postedDate(LocalDateTime.now().minusDays(1))
                .build());

        jobs.add(NormalizedJob.builder()
                .title("Senior Frontend Engineer (React/TypeScript)")
                .companyName("Vercel")
                .location("New York, NY (Remote)")
                .description("Shape the future of Web development. Optimize rendering architectures and developer experience tools. Required: React, Next.js, and high performance CSS.")
                .sourceUrl("https://vercel.com/careers")
                .sourcePlatform(getPlatformName())
                .apiUniqueId("git-job-2")
                .salaryRange("$150,000 - $190,000")
                .postedDate(LocalDateTime.now().minusDays(2))
                .build());

        jobs.add(NormalizedJob.builder()
                .title("Software Developer (Java Core)")
                .companyName("Red Hat")
                .location("Boston, MA (Hybrid)")
                .description("Help maintain open-source Java runtime frameworks. Experience with JVM internals, garbage collection tuning, and Quarkus is a major plus.")
                .sourceUrl("https://redhat.com/careers")
                .sourcePlatform(getPlatformName())
                .apiUniqueId("git-job-3")
                .salaryRange("$130,000 - $160,000")
                .postedDate(LocalDateTime.now().minusDays(3))
                .build());

        return jobs;
    }
}
