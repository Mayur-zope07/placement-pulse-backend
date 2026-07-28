package com.placementpulse.tracker.scheduler;

import com.placementpulse.tracker.model.Application;
import com.placementpulse.tracker.model.ApplicationStatus;
import com.placementpulse.tracker.model.StatusEvent;
import com.placementpulse.tracker.model.User;
import com.placementpulse.tracker.repository.ApplicationRepository;
import com.placementpulse.tracker.repository.StatusEventRepository;
import com.placementpulse.tracker.repository.UserRepository;
import com.placementpulse.tracker.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
@RequiredArgsConstructor
public class GhostingDetectionScheduler {

    private final UserRepository userRepository;
    private final ApplicationRepository applicationRepository;
    private final StatusEventRepository statusEventRepository;
    private final AnalyticsService analyticsService;

    // Runs nightly at 2:00 AM
    @Scheduled(cron = "0 0 2 * * ?")
    @Transactional
    public void runNightlyGhostingDetection() {
        List<User> users = userRepository.findAll();
        
        for (User user : users) {
            List<Application> apps = applicationRepository.findByUserId(user.getId());
            double ghostThresholdDays = analyticsService.calculateGhostThreshold(user.getId(), apps);

            for (Application app : apps) {
                if (app.getCurrentStatus() == ApplicationStatus.APPLIED || app.getCurrentStatus() == ApplicationStatus.ACK) {
                    long idleDays = ChronoUnit.DAYS.between(app.getLastUpdated(), LocalDateTime.now());
                    
                    if (idleDays > ghostThresholdDays) {
                        app.setCurrentStatus(ApplicationStatus.LIKELY_GHOSTED);
                        applicationRepository.save(app);

                        StatusEvent event = StatusEvent.builder()
                                .application(app)
                                .status(ApplicationStatus.LIKELY_GHOSTED)
                                .detectedAt(LocalDateTime.now())
                                .build();
                        statusEventRepository.save(event);
                    }
                }
            }
        }
    }
}
