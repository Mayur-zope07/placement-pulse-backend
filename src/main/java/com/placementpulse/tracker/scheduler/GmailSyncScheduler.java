package com.placementpulse.tracker.scheduler;

import com.placementpulse.tracker.model.User;
import com.placementpulse.tracker.repository.UserRepository;
import com.placementpulse.tracker.service.GmailSyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class GmailSyncScheduler {

    private final UserRepository userRepository;
    private final GmailSyncService gmailSyncService;

    // Runs every 30 minutes (1800000 ms)
    @Scheduled(fixedRate = 1800000)
    public void runPeriodicSync() {
        List<User> users = userRepository.findAll();
        for (User user : users) {
            try {
                gmailSyncService.syncUserEmails(user.getId());
            } catch (Exception e) {
                // Log sync error for user
            }
        }
    }
}
