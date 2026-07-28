package com.placementpulse.tracker.controller;

import com.placementpulse.tracker.model.User;
import com.placementpulse.tracker.service.GmailSyncService;
import com.placementpulse.tracker.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/sync")
@RequiredArgsConstructor
public class SyncController {

    private final GmailSyncService gmailSyncService;
    private final UserService userService;

    @PostMapping("/gmail")
    public ResponseEntity<?> triggerGmailSync() {
        User user = userService.getAuthenticatedUser();
        try {
            gmailSyncService.syncUserEmails(user.getId());
            return ResponseEntity.ok(Map.of("message", "Gmail sync triggered successfully"));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", "Sync failed: " + e.getMessage()));
        }
    }

    @GetMapping("/status")
    public ResponseEntity<?> getSyncStatus() {
        // Return dummy sync stats for local development
        return ResponseEntity.ok(Map.of(
                "lastSyncTime", LocalDateTime.now().minusMinutes(10),
                "emailsProcessedCount", 5
        ));
    }
}
