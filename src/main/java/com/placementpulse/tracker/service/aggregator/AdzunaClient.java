package com.placementpulse.tracker.service.aggregator;

import com.fasterxml.jackson.databind.JsonNode;
import com.placementpulse.tracker.dto.NormalizedJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class AdzunaClient implements JobClient {

    private static final Logger log = LoggerFactory.getLogger(AdzunaClient.class);
    private final WebClient webClient;

    @Value("${app.api.adzuna.app-id:}")
    private String appId;

    @Value("${app.api.adzuna.app-key:}")
    private String appKey;

    public AdzunaClient() {
        this.webClient = WebClient.builder()
                .baseUrl("https://api.adzuna.com/v1/api")
                .defaultHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/100.0.0.0 Safari/537.36")
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(2 * 1024 * 1024))
                .build();
    }

    @Override
    public List<NormalizedJob> fetchJobs(String keyword, int limit) {
        if (appId == null || appId.isEmpty() || appKey == null || appKey.isEmpty()) {
            log.warn("Adzuna API credentials not configured. Using fallback mock jobs.");
            return getMockJobs(keyword, limit);
        }

        log.info("Fetching jobs from Adzuna with keyword: {}", keyword);
        List<NormalizedJob> jobs = new ArrayList<>();
        try {
            String what = (keyword == null || keyword.isEmpty()) ? "developer" : keyword;
            JsonNode response = webClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/jobs/in/search/1")
                            .queryParam("app_id", appId)
                            .queryParam("app_key", appKey)
                            .queryParam("results_per_page", limit)
                            .queryParam("what", what)
                            .build())
                    .retrieve()
                    .bodyToMono(JsonNode.class)
                    .block();

            if (response != null && response.has("results")) {
                JsonNode results = response.get("results");
                for (JsonNode node : results) {
                    String id = node.path("id").asText();
                    String title = node.path("title").asText();
                    String description = node.path("description").asText();
                    String url = node.path("redirect_url").asText();
                    
                    String companyName = "Unknown Company";
                    if (node.has("company")) {
                        companyName = node.get("company").path("display_name").asText();
                    }

                    String location = "India";
                    if (node.has("location")) {
                        location = node.get("location").path("display_name").asText();
                    }

                    double salaryMin = node.path("salary_min").asDouble();
                    double salaryMax = node.path("salary_max").asDouble();
                    String salaryRange = null;
                    if (salaryMin > 0 && salaryMax > 0) {
                        salaryRange = String.format("$%.0f - $%.0f", salaryMin, salaryMax);
                    } else if (salaryMin > 0) {
                        salaryRange = String.format("$%.0f+", salaryMin);
                    }

                    String createdStr = node.path("created").asText();
                    LocalDateTime postedDate;
                    try {
                        if (createdStr.length() >= 19) {
                            postedDate = LocalDateTime.parse(createdStr.substring(0, 19));
                        } else {
                            postedDate = LocalDateTime.now();
                        }
                    } catch (Exception e) {
                        postedDate = LocalDateTime.now();
                    }

                    jobs.add(NormalizedJob.builder()
                            .title(title)
                            .companyName(companyName)
                            .location(location)
                            .description(description)
                            .sourceUrl(url)
                            .sourcePlatform(getPlatformName())
                            .apiUniqueId(id)
                            .salaryRange(salaryRange)
                            .postedDate(postedDate)
                            .build());
                }
            }
        } catch (Exception e) {
            log.warn("Failed to fetch jobs from Adzuna: {}. Using fallback mock data.", e.getMessage());
            jobs.addAll(getMockJobs(keyword, limit));
        }
        return jobs;
    }

    @Override
    public String getPlatformName() {
        return "Adzuna";
    }

    private List<NormalizedJob> getMockJobs(String keyword, int limit) {
        List<NormalizedJob> mocks = new ArrayList<>();
        mocks.add(NormalizedJob.builder()
                .title("Full Stack Developer (React & Node.js)")
                .companyName("InnovateTech Solutions")
                .location("Bangalore, India (Hybrid)")
                .description("We are looking for a mid-to-senior Full Stack Developer with experience in React and Node.js to join our core development team.")
                .sourceUrl("https://www.adzuna.in/jobs/mock-se-react")
                .sourcePlatform(getPlatformName())
                .apiUniqueId("mock-adzuna-bangalore-1")
                .salaryRange("₹12,00,000 - ₹18,00,000")
                .postedDate(LocalDateTime.now().minusDays(1))
                .build());

        mocks.add(NormalizedJob.builder()
                .title("Backend Engineer (Spring Boot & Java)")
                .companyName("Cognitive Systems")
                .location("Pune, India (Remote)")
                .description("Join our engineering team to build scalable microservices. Java 17 and Spring Boot experience is required.")
                .sourceUrl("https://www.adzuna.in/jobs/mock-se-spring")
                .sourcePlatform(getPlatformName())
                .apiUniqueId("mock-adzuna-pune-2")
                .salaryRange("₹10,00,000 - ₹15,00,000")
                .postedDate(LocalDateTime.now().minusDays(2))
                .build());

        mocks.add(NormalizedJob.builder()
                .title("Web Developer Intern")
                .companyName("InnovateTech Solutions")
                .location("Pune, India (Hybrid)")
                .description("Looking for a passionate Web Development Intern to build frontend features using React. HTML, CSS, JavaScript, and basic React knowledge is required.")
                .sourceUrl("https://www.adzuna.in/jobs/mock-web-intern")
                .sourcePlatform(getPlatformName())
                .apiUniqueId("mock-adzuna-intern-3")
                .salaryRange("₹15,000 - ₹25,000 /month")
                .postedDate(LocalDateTime.now().minusDays(1))
                .build());
        return mocks;
    }
}
