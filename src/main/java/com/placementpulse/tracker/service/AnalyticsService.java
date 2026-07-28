package com.placementpulse.tracker.service;

import com.placementpulse.tracker.dto.AnalyticsSummaryResponse;
import com.placementpulse.tracker.dto.CompanyAnalyticsResponse;
import com.placementpulse.tracker.model.*;
import com.placementpulse.tracker.repository.ApplicationRepository;
import com.placementpulse.tracker.repository.StatusEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime; 
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final ApplicationRepository applicationRepository;
    private final StatusEventRepository statusEventRepository;
    private final UserService userService;

    @Transactional(readOnly = true)
    public AnalyticsSummaryResponse getSummary() {
        User user = userService.getAuthenticatedUser();
        List<Application> apps = applicationRepository.findByUserId(user.getId());

        if (apps.isEmpty()) {
            return new AnalyticsSummaryResponse(0, 0.0, 0.0, 0.0);
        }

        long totalApps = apps.size();
        long respondedCount = 0;
        long ghostedCount = 0;
        long totalResponseTimeDays = 0;
        long resolvedResponseCount = 0;

        double ghostThresholdDays = calculateGhostThreshold(user.getId(), apps);

        for (Application app : apps) {
            // Check status timeline to find first response (ACK -> INTERVIEW/REJECT/OFFER or APPLIED -> ACK/INTERVIEW/REJECT/OFFER)
            List<StatusEvent> timeline = statusEventRepository.findByApplicationIdOrderByDetectedAtAsc(app.getId());
            
            boolean gotResponse = false;
            StatusEvent applicationEvent = null;
            StatusEvent firstResponseEvent = null;

            for (StatusEvent event : timeline) {
                if (event.getStatus() == ApplicationStatus.APPLIED) {
                    applicationEvent = event;
                } else if (event.getStatus() == ApplicationStatus.ACK && applicationEvent == null) {
                    applicationEvent = event; // use ACK as fallback apply
                } else if (event.getStatus() != ApplicationStatus.APPLIED && event.getStatus() != ApplicationStatus.ACK) {
                    gotResponse = true;
                    firstResponseEvent = event;
                    break;
                }
            }

            if (gotResponse) {
                respondedCount++;
                if (applicationEvent != null && firstResponseEvent != null) {
                    long days = ChronoUnit.DAYS.between(applicationEvent.getDetectedAt().toLocalDate(), firstResponseEvent.getDetectedAt().toLocalDate());
                    totalResponseTimeDays += Math.max(0, days);
                    resolvedResponseCount++;
                }
            } else {
                // Not responded yet. Is it ghosted?
                if (app.getCurrentStatus() == ApplicationStatus.LIKELY_GHOSTED) {
                    ghostedCount++;
                } else if (app.getCurrentStatus() == ApplicationStatus.APPLIED || app.getCurrentStatus() == ApplicationStatus.ACK) {
                    long idleDays = ChronoUnit.DAYS.between(app.getLastUpdated(), LocalDateTime.now());
                    if (idleDays > ghostThresholdDays) {
                        ghostedCount++;
                    }
                }
            }
        }

        double responseRate = (double) respondedCount / totalApps;
        double avgResponseTime = resolvedResponseCount > 0 ? (double) totalResponseTimeDays / resolvedResponseCount : 0.0;
        double ghostingRate = (double) ghostedCount / totalApps;

        return new AnalyticsSummaryResponse(totalApps, responseRate, avgResponseTime, ghostingRate);
    }

    @Transactional(readOnly = true)
    public List<CompanyAnalyticsResponse> getByCompany() {
        User user = userService.getAuthenticatedUser();
        List<Application> apps = applicationRepository.findByUserId(user.getId());

        if (apps.isEmpty()) {
            return Collections.emptyList();
        }

        double ghostThresholdDays = calculateGhostThreshold(user.getId(), apps);

        // Group applications by Company
        Map<Company, List<Application>> byCompany = apps.stream()
                .collect(Collectors.groupingBy(Application::getCompany));

        List<CompanyAnalyticsResponse> results = new ArrayList<>();

        for (Map.Entry<Company, List<Application>> entry : byCompany.entrySet()) {
            Company company = entry.getKey();
            List<Application> companyApps = entry.getValue();

            long totalCompanyApps = companyApps.size();
            long respondedCount = 0;
            long ghostedCount = 0;
            long totalResponseTimeDays = 0;
            long resolvedResponseCount = 0;

            for (Application app : companyApps) {
                List<StatusEvent> timeline = statusEventRepository.findByApplicationIdOrderByDetectedAtAsc(app.getId());
                boolean gotResponse = false;
                StatusEvent applicationEvent = null;
                StatusEvent firstResponseEvent = null;

                for (StatusEvent event : timeline) {
                    if (event.getStatus() == ApplicationStatus.APPLIED) {
                        applicationEvent = event;
                    } else if (event.getStatus() == ApplicationStatus.ACK && applicationEvent == null) {
                        applicationEvent = event;
                    } else if (event.getStatus() != ApplicationStatus.APPLIED && event.getStatus() != ApplicationStatus.ACK) {
                        gotResponse = true;
                        firstResponseEvent = event;
                        break;
                    }
                }

                if (gotResponse) {
                    respondedCount++;
                    if (applicationEvent != null && firstResponseEvent != null) {
                        long days = ChronoUnit.DAYS.between(applicationEvent.getDetectedAt().toLocalDate(), firstResponseEvent.getDetectedAt().toLocalDate());
                        totalResponseTimeDays += Math.max(0, days);
                        resolvedResponseCount++;
                    }
                } else {
                    if (app.getCurrentStatus() == ApplicationStatus.LIKELY_GHOSTED) {
                        ghostedCount++;
                    } else if (app.getCurrentStatus() == ApplicationStatus.APPLIED || app.getCurrentStatus() == ApplicationStatus.ACK) {
                        long idleDays = ChronoUnit.DAYS.between(app.getLastUpdated(), LocalDateTime.now());
                        if (idleDays > ghostThresholdDays) {
                            ghostedCount++;
                        }
                    }
                }
            }

            double responseRate = (double) respondedCount / totalCompanyApps;
            double avgResponseTime = resolvedResponseCount > 0 ? (double) totalResponseTimeDays / resolvedResponseCount : 0.0;
            double ghostingRate = (double) ghostedCount / totalCompanyApps;

            results.add(new CompanyAnalyticsResponse(
                    company.getId(),
                    company.getName(),
                    company.getDomain(),
                    totalCompanyApps,
                    responseRate,
                    avgResponseTime,
                    ghostingRate
            ));
        }

        return results;
    }

    /**
     * Ghosting threshold is calculated as the 75th percentile of response times for resolved applications.
     * Floor is 14 days.
     */
    public double calculateGhostThreshold(Long userId, List<Application> userApps) {
        List<Long> responseTimes = new ArrayList<>();

        for (Application app : userApps) {
            List<StatusEvent> timeline = statusEventRepository.findByApplicationIdOrderByDetectedAtAsc(app.getId());
            StatusEvent applyEvent = null;
            StatusEvent responseEvent = null;

            for (StatusEvent event : timeline) {
                if (event.getStatus() == ApplicationStatus.APPLIED) {
                    applyEvent = event;
                } else if (event.getStatus() == ApplicationStatus.ACK && applyEvent == null) {
                    applyEvent = event;
                } else if (event.getStatus() != ApplicationStatus.APPLIED && event.getStatus() != ApplicationStatus.ACK) {
                    responseEvent = event;
                    break;
                }
            }

            if (applyEvent != null && responseEvent != null) {
                long days = ChronoUnit.DAYS.between(applyEvent.getDetectedAt().toLocalDate(), responseEvent.getDetectedAt().toLocalDate());
                responseTimes.add(Math.max(0, days));
            }
        }

        if (responseTimes.isEmpty()) {
            return 14.0; // Floor threshold
        }

        Collections.sort(responseTimes);
        int index = (int) Math.ceil(0.75 * responseTimes.size()) - 1;
        long percentileValue = responseTimes.get(Math.max(0, index));

        return Math.max(14.0, percentileValue);
    }
}
