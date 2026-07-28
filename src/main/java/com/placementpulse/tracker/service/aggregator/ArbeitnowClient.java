package com.placementpulse.tracker.service.aggregator;

import com.fasterxml.jackson.databind.JsonNode;
import com.placementpulse.tracker.dto.NormalizedJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Component
public class ArbeitnowClient implements JobClient {

    private static final Logger log = LoggerFactory.getLogger(ArbeitnowClient.class);
    private final WebClient webClient;

    public ArbeitnowClient() {
        this.webClient = WebClient.builder()
                .baseUrl("https://www.arbeitnow.com/api/job-board-api")
                .defaultHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/100.0.0.0 Safari/537.36")
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(2 * 1024 * 1024))
                .build();
    }

    @Override
    public List<NormalizedJob> fetchJobs(String keyword, int limit) {
        log.info("Fetching jobs from Arbeitnow with keyword: {}", keyword);
        List<NormalizedJob> jobs = new ArrayList<>();
        try {
            JsonNode response = webClient.get()
                    .retrieve()
                    .bodyToMono(JsonNode.class)
                    .block();

            if (response != null && response.has("data")) {
                JsonNode dataNode = response.get("data");
                int count = 0;
                for (JsonNode node : dataNode) {
                    if (count >= limit) break;

                    String title = node.path("title").asText();
                    String companyName = node.path("company_name").asText();
                    String description = node.path("description").asText();
                    String location = node.path("location").asText();
                    String url = node.path("url").asText();
                    String apiUniqueId = node.path("slug").asText();
                    long createdAtEpoch = node.path("created_at").asLong();

                    if (keyword != null && !keyword.isEmpty()) {
                        String k = keyword.toLowerCase();
                        if (!title.toLowerCase().contains(k) && 
                            !companyName.toLowerCase().contains(k) && 
                            !description.toLowerCase().contains(k)) {
                            continue;
                        }
                    }

                    LocalDateTime postedDate = LocalDateTime.ofInstant(
                            Instant.ofEpochSecond(createdAtEpoch), ZoneId.systemDefault());

                    jobs.add(NormalizedJob.builder()
                            .title(title)
                            .companyName(companyName)
                            .location(location)
                            .description(description)
                            .sourceUrl(url)
                            .sourcePlatform(getPlatformName())
                            .apiUniqueId(apiUniqueId)
                            .salaryRange(null)
                            .postedDate(postedDate)
                            .build());
                    count++;
                }
            }
        } catch (Exception e) {
            log.warn("Failed to fetch jobs from Arbeitnow: {}. Using fallback mock data.", e.getMessage());
            jobs.addAll(getMockJobs(keyword, limit));
        }
        return jobs;
    }

    @Override
    public String getPlatformName() {
        return "Arbeitnow";
    }

    private List<NormalizedJob> getMockJobs(String keyword, int limit) {
        List<NormalizedJob> mocks = new ArrayList<>();
        mocks.add(NormalizedJob.builder()
                .title("Full Stack Developer (React / Spring Boot)")
                .companyName("Arbeitnow Tech Corp")
                .location("Pune, India (Remote)")
                .description("Looking for a skilled developer with React and Spring Boot experience. Will collaborate on enterprise job tracker systems.")
                .sourceUrl("https://www.arbeitnow.com/jobs/react-spring-boot")
                .sourcePlatform(getPlatformName())
                .apiUniqueId("mock-arbeitnow-india-1")
                .salaryRange("₹12,00,000 - ₹16,00,000")
                .postedDate(LocalDateTime.now().minusDays(1))
                .build());

        mocks.add(NormalizedJob.builder()
                .title("Software Engineering Intern")
                .companyName("Arbeitnow Tech Corp")
                .location("Mumbai, India (Hybrid)")
                .description("We are looking for a Software Engineering Intern with solid programming fundamentals. Experience in Java or JavaScript is a plus.")
                .sourceUrl("https://www.arbeitnow.com/jobs/se-intern")
                .sourcePlatform(getPlatformName())
                .apiUniqueId("mock-arbeitnow-intern-2")
                .salaryRange("₹25,000 - ₹35,000 /month")
                .postedDate(LocalDateTime.now().minusDays(1))
                .build());
        return mocks;
    }
}
