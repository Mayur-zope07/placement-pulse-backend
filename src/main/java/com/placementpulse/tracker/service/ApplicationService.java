package com.placementpulse.tracker.service;

import com.placementpulse.tracker.dto.ApplicationRequest;
import com.placementpulse.tracker.dto.ApplicationResponse;
import com.placementpulse.tracker.dto.StatusEventResponse;
import com.placementpulse.tracker.model.*;
import com.placementpulse.tracker.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final CompanyRepository companyRepository;
    private final StatusEventRepository statusEventRepository;
    private final UserService userService;

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getApplications(ApplicationStatus status, Long companyId) {
        User user = userService.getAuthenticatedUser();
        List<Application> apps = applicationRepository.findByUserIdAndFilters(user.getId(), status, companyId);
        return apps.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Transactional
    public ApplicationResponse createApplication(ApplicationRequest request) {
        User user = userService.getAuthenticatedUser();
        
        Company company = companyRepository.findByDomain(request.companyDomain())
                .orElseGet(() -> companyRepository.save(
                        Company.builder()
                                .name(request.companyName())
                                .domain(request.companyDomain())
                                .build()
                ));

        Application app = Application.builder()
                .user(user)
                .company(company)
                .role(request.role())
                .source(ApplicationSource.MANUAL)
                .appliedDate(request.appliedDate())
                .currentStatus(request.status())
                .build();
        
        app = applicationRepository.save(app);

        // Add initial status event
        StatusEvent event = StatusEvent.builder()
                .application(app)
                .status(request.status())
                .detectedAt(LocalDateTime.now())
                .build();
        statusEventRepository.save(event);

        return mapToResponse(app);
    }

    @Transactional(readOnly = true)
    public ApplicationResponse getApplicationById(Long id) {
        User user = userService.getAuthenticatedUser();
        Application app = applicationRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Application not found"));
        return mapToResponse(app);
    }

    @Transactional(readOnly = true)
    public List<StatusEventResponse> getStatusTimeline(Long applicationId) {
        User user = userService.getAuthenticatedUser();
        // verify application ownership
        applicationRepository.findByIdAndUserId(applicationId, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Application not found"));

        return statusEventRepository.findByApplicationIdOrderByDetectedAtAsc(applicationId)
                .stream()
                .map(event -> new StatusEventResponse(
                        event.getId(),
                        event.getStatus(),
                        event.getDetectedAt(),
                        event.getSourceEmail() != null ? event.getSourceEmail().getSubject() : "Manual Update",
                        event.getConfidenceScore()
                ))
                .collect(Collectors.toList());
    }

    @Transactional
    public ApplicationResponse updateStatus(Long id, ApplicationStatus newStatus) {
        User user = userService.getAuthenticatedUser();
        Application app = applicationRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Application not found"));

        app.setCurrentStatus(newStatus);
        app = applicationRepository.save(app);

        StatusEvent event = StatusEvent.builder()
                .application(app)
                .status(newStatus)
                .detectedAt(LocalDateTime.now())
                .build();
        statusEventRepository.save(event);

        return mapToResponse(app);
    }

    @Transactional
    public void deleteApplication(Long id) {
        User user = userService.getAuthenticatedUser();
        Application app = applicationRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Application not found"));
        applicationRepository.delete(app);
    }

    private ApplicationResponse mapToResponse(Application app) {
        return new ApplicationResponse(
                app.getId(),
                app.getCompany().getId(),
                app.getCompany().getName(),
                app.getCompany().getDomain(),
                app.getRole(),
                app.getSource(),
                app.getAppliedDate(),
                app.getCurrentStatus(),
                app.getLastUpdated()
        );
    }
}
