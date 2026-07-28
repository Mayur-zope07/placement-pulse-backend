package com.placementpulse.tracker.service.aggregator;

import com.fasterxml.jackson.databind.JsonNode;
import com.placementpulse.tracker.dto.NormalizedJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class JoobleClient implements JobClient {

    private static final Logger log = LoggerFactory.getLogger(JoobleClient.class);
    private final WebClient webClient;

    @Value("${app.api.jooble.key:}")
    private String apiKey;

    public JoobleClient() {
        this.webClient = WebClient.builder()
                .baseUrl("https://jooble.org/api/people/jobs")
                .defaultHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/100.0.0.0 Safari/537.36")
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(2 * 1024 * 1024))
                .build();
    }

    @Override
    public List<NormalizedJob> fetchJobs(String keyword, int limit) {
        if (apiKey == null || apiKey.isEmpty()) {
            log.warn("Jooble API key not configured. Using fallback mock jobs.");
            return getMockJobs(keyword, limit);
        }

        log.info("Fetching jobs from Jooble with keyword: {}", keyword);
        List<NormalizedJob> jobs = new ArrayList<>();
        try {
            Map<String, String> requestBody = new HashMap<>();
            requestBody.put("keywords", (keyword == null || keyword.isEmpty()) ? "developer" : keyword);
            requestBody.put("location", "India");

            JsonNode response = webClient.post()
                    .uri("/" + apiKey)
                    .body(Mono.just(requestBody), Map.class)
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
                    String location = node.path("location").asText();
                    String snippet = node.path("snippet").asText();
                    String salary = node.path("salary").asText();
                    String link = node.path("link").asText();
                    String companyName = node.path("company").asText();
                    String updatedStr = node.path("updated").asText();

                    LocalDateTime postedDate;
                    try {
                        if (updatedStr.length() >= 19) {
                            postedDate = LocalDateTime.parse(updatedStr.substring(0, 19));
                        } else {
                            postedDate = LocalDateTime.now();
                        }
                    } catch (Exception e) {
                        postedDate = LocalDateTime.now();
                    }

                    jobs.add(NormalizedJob.builder()
                            .title(title)
                            .companyName(companyName.isEmpty() ? "Unknown Company" : companyName)
                            .location(location.isEmpty() ? "India" : location)
                            .description(snippet)
                            .sourceUrl(link)
                            .sourcePlatform(getPlatformName())
                            .apiUniqueId(id)
                            .salaryRange(salary.isEmpty() ? null : salary)
                            .postedDate(postedDate)
                            .build());
                    count++;
                }
            }
        } catch (Exception e) {
            log.warn("Failed to fetch jobs from Jooble: {}. Using fallback mock data.", e.getMessage());
            jobs.addAll(getMockJobs(keyword, limit));
        }
        return jobs;
    }

    @Override
    public String getPlatformName() {
        return "Jooble";
    }

    private List<NormalizedJob> getMockJobs(String keyword, int limit) {
        List<NormalizedJob> mocks = new ArrayList<>();
        mocks.add(NormalizedJob.builder()
                .title("Software Engineer (Frontend / UI)")
                .companyName("Jooble Staffing Services India")
                .location("Pune, India (Remote)")
                .description("Seeking a Frontend Developer to build clean user interfaces. Strong proficiency with HTML, CSS, JavaScript, and React is desired.")
                .sourceUrl("https://jooble.org/jobs/mock-frontend-dev")
                .sourcePlatform(getPlatformName())
                .apiUniqueId("mock-jooble-pune-1")
                .salaryRange("₹8,00,000 - ₹12,00,000")
                .postedDate(LocalDateTime.now().minusDays(1))
                .build());

        mocks.add(NormalizedJob.builder()
                .title("Data Engineer")
                .companyName("Analytics Core Corp")
                .location("Bangalore, India (Hybrid)")
                .description("Looking for a Data Engineer to design and implement robust ETL pipelines. Proficient in Python, SQL, and AWS services.")
                .sourceUrl("https://jooble.org/jobs/mock-data-eng")
                .sourcePlatform(getPlatformName())
                .apiUniqueId("mock-jooble-bangalore-2")
                .salaryRange("₹14,00,000 - ₹20,00,000")
                .postedDate(LocalDateTime.now().minusDays(2))
                .build());

        mocks.add(NormalizedJob.builder()
                .title("DevOps Engineer Intern")
                .companyName("CloudScale Systems")
                .location("Hyderabad, India (Hybrid)")
                .description("Passionate about infrastructure automation? Join us as a DevOps Intern. Experience with Linux commands, basic Docker, and Git is required.")
                .sourceUrl("https://jooble.org/jobs/mock-devops-intern")
                .sourcePlatform(getPlatformName())
                .apiUniqueId("mock-jooble-intern-3")
                .salaryRange("₹20,000 - ₹30,000 /month")
                .postedDate(LocalDateTime.now().minusDays(1))
                .build());
        return mocks;
    }
}
