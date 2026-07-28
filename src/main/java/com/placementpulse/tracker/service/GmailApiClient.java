package com.placementpulse.tracker.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class GmailApiClient {

    private final WebClient gmailWebClient;

    public record GmailMessage(String id, String threadId, String snippet, String subject, String body, String fromEmail) {}

    public List<GmailMessage> fetchNewMessages(String accessToken, long sinceEpochSeconds) {
        // Implementation of Gmail API fetch calls:
        // 1. GET /users/me/messages with q="after:sinceEpochSeconds"
        // 2. Fetch individual message detail for body + headers
        return Collections.emptyList();
    }
}
