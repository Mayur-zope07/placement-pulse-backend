package com.placementpulse.tracker.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class GmailConfig {

    @Bean
    public WebClient gmailWebClient() {
        return WebClient.builder()
                .baseUrl("https://gmail.googleapis.com/gmail/v1")
                .build();
    }
}
