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
public class GoogleJobsClient implements JobClient {

    private static final Logger log = LoggerFactory.getLogger(GoogleJobsClient.class);
    private final WebClient webClient;

    @Value("${app.api.serper.key:}")
    private String apiKey;

    public GoogleJobsClient() {
        this.webClient = WebClient.builder()
                .baseUrl("https://google.serper.dev")
                .defaultHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/100.0.0.0 Safari/537.36")
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(2 * 1024 * 1024))
                .build();
    }

    @Override
    public List<NormalizedJob> fetchJobs(String keyword, int limit) {
        if (apiKey == null || apiKey.isEmpty()) {
            log.warn("Serper (Google Jobs) API key not configured. Using fallback mock jobs.");
            return getMockJobs(keyword, limit);
        }

        log.info("Fetching jobs from Google Jobs (Serper) with keyword: {}", keyword);
        List<NormalizedJob> jobs = new ArrayList<>();
        try {
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("q", (keyword == null || keyword.isEmpty()) ? "software engineer" : keyword);
            requestBody.put("gl", "in");
            requestBody.put("hl", "en");

            JsonNode response = webClient.post()
                    .uri("/jobs")
                    .header("X-API-KEY", apiKey)
                    .header("Content-Type", "application/json")
                    .body(Mono.just(requestBody), Map.class)
                    .retrieve()
                    .bodyToMono(JsonNode.class)
                    .block();

            if (response != null && response.has("jobs")) {
                JsonNode jobsNode = response.get("jobs");
                int count = 0;
                for (JsonNode node : jobsNode) {
                    if (count >= limit) break;

                    String title = node.path("title").asText();
                    String company = node.path("company").asText();
                    String location = node.path("location").asText();
                    String description = node.path("description").asText();
                    
                    // Serper provides job providers list
                    String link = "https://google.com/search?q=jobs+" + title.replace(" ", "+");
                    if (node.has("jobProviders") && node.get("jobProviders").size() > 0) {
                        link = node.get("jobProviders").get(0).path("link").asText();
                    }

                    // A unique ID can be created from hashing the title, company and location
                    String rawId = company + "-" + title + "-" + location;
                    String apiUniqueId = Integer.toHexString(rawId.hashCode());

                    // Dates are often relative string like "3 days ago" or "1 hour ago"
                    LocalDateTime postedDate = LocalDateTime.now(); // default to now or parse if possible

                    jobs.add(NormalizedJob.builder()
                            .title(title)
                            .companyName(company.isEmpty() ? "Unknown Company" : company)
                            .location(location.isEmpty() ? "India" : location)
                            .description(description)
                            .sourceUrl(link)
                            .sourcePlatform(getPlatformName())
                            .apiUniqueId(apiUniqueId)
                            .salaryRange(null)
                            .postedDate(postedDate)
                            .build());
                    count++;
                }
            }
        } catch (Exception e) {
            log.warn("Failed to fetch jobs from Google Jobs (Serper): {}. Using fallback mock data.", e.getMessage());
            jobs.addAll(getMockJobs(keyword, limit));
        }
        return jobs;
    }

    @Override
    public String getPlatformName() {
        return "Google Jobs";
    }

    private List<NormalizedJob> getMockJobs(String keyword, int limit) {
        List<NormalizedJob> mocks = new ArrayList<>();
        mocks.add(NormalizedJob.builder()
                .title("Software Engineer (Google Cloud Platform)")
                .companyName("Google India Pvt Ltd")
                .location("Hyderabad, India (Hybrid)")
                .description("Build scalable distributed services and storage architectures for GCP. We are looking for engineers with Java, Go, or Python experience.")
                .sourceUrl("https://careers.google.com/jobs/results/mock-hyderabad-se")
                .sourcePlatform(getPlatformName())
                .apiUniqueId("mock-googlejobs-hyderabad-1")
                .salaryRange("₹24,00,000 - ₹35,00,000")
                .postedDate(LocalDateTime.now())
                .build());

        mocks.add(NormalizedJob.builder()
                .title("Frontend Developer (React)")
                .companyName("FinTech Innovations India")
                .location("Mumbai, India (Remote)")
                .description("Looking for a highly skilled React developer to build clean and optimized web clients for our financial platform.")
                .sourceUrl("https://careers.fintech.in/jobs/mock-mumbai-react")
                .sourcePlatform(getPlatformName())
                .apiUniqueId("mock-googlejobs-mumbai-2")
                .salaryRange("₹14,00,000 - ₹20,00,000")
                .postedDate(LocalDateTime.now().minusDays(1))
                .build());

        mocks.add(NormalizedJob.builder()
                .title("Machine Learning Intern")
                .companyName("Google India Pvt Ltd")
                .location("Bangalore, India (Hybrid)")
                .description("Work with GCP research teams to implement machine learning architectures. Strong Python and TensorFlow / PyTorch knowledge is required.")
                .sourceUrl("https://careers.google.com/jobs/results/mock-bangalore-ml-intern")
                .sourcePlatform(getPlatformName())
                .apiUniqueId("mock-googlejobs-intern-3")
                .salaryRange("₹40,000 - ₹60,000 /month")
                .postedDate(LocalDateTime.now().minusDays(1))
                .build());
        return mocks;
    }
}
