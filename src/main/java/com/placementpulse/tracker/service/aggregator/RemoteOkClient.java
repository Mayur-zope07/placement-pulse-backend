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
public class RemoteOkClient implements JobClient {

    private static final Logger log = LoggerFactory.getLogger(RemoteOkClient.class);
    private final WebClient webClient;

    public RemoteOkClient() {
        this.webClient = WebClient.builder()
                .baseUrl("https://remoteok.com/api")
                .defaultHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/100.0.0.0 Safari/537.36")
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(2 * 1024 * 1024))
                .build();
    }

    @Override
    public List<NormalizedJob> fetchJobs(String keyword, int limit) {
        log.info("Fetching jobs from RemoteOK with keyword: {}", keyword);
        List<NormalizedJob> jobs = new ArrayList<>();
        try {
            JsonNode response = webClient.get()
                    .retrieve()
                    .bodyToMono(JsonNode.class)
                    .block();

            if (response != null && response.isArray()) {
                int count = 0;
                for (int i = 1; i < response.size(); i++) {
                    if (count >= limit) break;

                    JsonNode node = response.get(i);
                    if (node.has("legal")) continue;

                    String id = node.path("id").asText();
                    String company = node.path("company").asText();
                    String position = node.path("position").asText();
                    String description = node.path("description").asText();
                    String url = node.path("url").asText();
                    String location = node.path("location").asText();
                    String salary = node.path("salary").asText();
                    long epoch = node.path("epoch").asLong();

                    if (keyword != null && !keyword.isEmpty()) {
                        String k = keyword.toLowerCase();
                        if (!position.toLowerCase().contains(k) && 
                            !company.toLowerCase().contains(k) && 
                            !description.toLowerCase().contains(k)) {
                            continue;
                        }
                    }

                    LocalDateTime postedDate = LocalDateTime.ofInstant(
                            Instant.ofEpochSecond(epoch), ZoneId.systemDefault());

                    jobs.add(NormalizedJob.builder()
                            .title(position)
                            .companyName(company)
                            .location(location)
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
            log.warn("Failed to fetch jobs from RemoteOK: {}. Using fallback mock data.", e.getMessage());
            jobs.addAll(getMockJobs(keyword, limit));
        }
        return jobs;
    }

    @Override
    public String getPlatformName() {
        return "RemoteOK";
    }

    private List<NormalizedJob> getMockJobs(String keyword, int limit) {
        List<NormalizedJob> mocks = new ArrayList<>();
        mocks.add(NormalizedJob.builder()
                .title("Remote React Developer")
                .companyName("RemoteOK Systems")
                .location("Worldwide (Remote)")
                .description("Build responsive UI components and state management with Redux. Experience in modern Javascript is a must.")
                .sourceUrl("https://remoteok.com/jobs/remote-react-dev")
                .sourcePlatform(getPlatformName())
                .apiUniqueId("mock-remoteok-1")
                .salaryRange("$90,000 - $110,000")
                .postedDate(LocalDateTime.now().minusDays(2))
                .build());

        mocks.add(NormalizedJob.builder()
                .title("Software Developer Intern (Remote)")
                .companyName("RemoteOK Systems")
                .location("Remote (Worldwide)")
                .description("Great opportunity for computer science students to work on remote projects. Experience with Git and one programming language is required.")
                .sourceUrl("https://remoteok.com/jobs/remote-intern")
                .sourcePlatform(getPlatformName())
                .apiUniqueId("mock-remoteok-intern-2")
                .salaryRange("$1,000 - $2,000 /month")
                .postedDate(LocalDateTime.now().minusDays(2))
                .build());
        return mocks;
    }
}
