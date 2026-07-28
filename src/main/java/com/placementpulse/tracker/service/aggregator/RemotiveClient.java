package com.placementpulse.tracker.service.aggregator;

import com.fasterxml.jackson.databind.JsonNode;
import com.placementpulse.tracker.dto.NormalizedJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Component
public class RemotiveClient implements JobClient {

    private static final Logger log = LoggerFactory.getLogger(RemotiveClient.class);
    private final WebClient webClient;

    public RemotiveClient() {
        this.webClient = WebClient.builder()
                .baseUrl("https://remotive.com/api")
                .defaultHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/100.0.0.0 Safari/537.36")
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(4 * 1024 * 1024))
                .build();
    }

    @Override
    public List<NormalizedJob> fetchJobs(String keyword, int limit) {
        log.info("Fetching jobs from Remotive with keyword: {}", keyword);
        List<NormalizedJob> jobs = new ArrayList<>();
        try {
            String uri = "/remote-jobs";
            if (keyword != null && !keyword.isEmpty()) {
                uri += "?search=" + keyword;
            }

            JsonNode response = webClient.get()
                    .uri(uri)
                    .retrieve()
                    .bodyToMono(JsonNode.class)
                    .block();

            if (response != null && response.has("jobs")) {
                JsonNode jobsNode = response.get("jobs");
                int count = 0;
                for (JsonNode node : jobsNode) {
                    if (count >= limit) break;

                    String id = node.path("id").asText();
                    String title = node.path("title").asText();
                    String companyName = node.path("company_name").asText();
                    String description = node.path("description").asText();
                    String url = node.path("url").asText();
                    String location = node.path("candidate_required_location").asText();
                    String salary = node.path("salary").asText();
                    String pubDateStr = node.path("publication_date").asText();

                    LocalDateTime postedDate;
                    try {
                        // Remotive dates are usually ISO-8601 strings like "2023-02-01T12:00:00"
                        if (pubDateStr.contains("T")) {
                            postedDate = LocalDateTime.parse(pubDateStr, DateTimeFormatter.ISO_DATE_TIME);
                        } else {
                            postedDate = LocalDateTime.now();
                        }
                    } catch (Exception dateEx) {
                        postedDate = LocalDateTime.now();
                    }

                    jobs.add(NormalizedJob.builder()
                            .title(title)
                            .companyName(companyName)
                            .location(location.isEmpty() ? "Remote" : location)
                            .description(description)
                            .sourceUrl(url)
                            .sourcePlatform(getPlatformName())
                            .apiUniqueId(id)
                            .salaryRange(salary.isEmpty() ? null : salary)
                            .postedDate(postedDate)
                            .build());
                    count++;
                }
            }
        } catch (Exception e) {
            log.warn("Failed to fetch jobs from Remotive: {}. Using fallback mock data.", e.getMessage());
            jobs.addAll(getMockJobs(keyword, limit));
        }
        return jobs;
    }

    @Override
    public String getPlatformName() {
        return "Remotive";
    }

    private List<NormalizedJob> getMockJobs(String keyword, int limit) {
        List<NormalizedJob> mocks = new ArrayList<>();
        mocks.add(NormalizedJob.builder()
                .title("Remote backend developer (Java)")
                .companyName("Remotive Enterprises")
                .location("USA / Europe (Remote)")
                .description("Looking for a Java backend engineer to write robust REST APIs and Spring Boot applications.")
                .sourceUrl("https://remotive.com/jobs/java-backend-dev")
                .sourcePlatform(getPlatformName())
                .apiUniqueId("mock-remotive-1")
                .salaryRange("$110,000 - $130,000")
                .postedDate(LocalDateTime.now().minusDays(3))
                .build());
        return mocks;
    }
}
