package com.placementpulse.tracker.service;

import com.placementpulse.tracker.classifier.EmailClassifier;
import com.placementpulse.tracker.model.*;
import com.placementpulse.tracker.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GmailSyncService {

    private final GmailApiClient gmailApiClient;
    private final GmailTokenRepository gmailTokenRepository;
    private final EmailLogRepository emailLogRepository;
    private final ApplicationRepository applicationRepository;
    private final CompanyRepository companyRepository;
    private final StatusEventRepository statusEventRepository;
    private final EmailClassifier emailClassifier;
    private final TokenEncryptionService tokenEncryptionService;

    @Transactional
    public void syncUserEmails(Long userId) {
        GmailToken token = gmailTokenRepository.findByUserId(userId)
                .orElse(null);
        if (token == null) {
            return;
        }

        String decryptedAccessToken = tokenEncryptionService.decrypt(token.getAccessToken());
        
        // Mock fetching messages since last check
        List<GmailApiClient.GmailMessage> messages = gmailApiClient.fetchNewMessages(decryptedAccessToken, 0);

        for (GmailApiClient.GmailMessage msg : messages) {
            if (emailLogRepository.existsByGmailMessageId(msg.id())) {
                continue;
            }

            EmailClassifier.ClassificationResult result = emailClassifier.classify(msg.subject(), msg.body());
            
            // Save email log
            EmailLog log = EmailLog.builder()
                    .user(token.getUser())
                    .gmailMessageId(msg.id())
                    .subject(msg.subject())
                    .snippet(msg.snippet())
                    .classifiedLabel(result.status().name())
                    .build();
            log = emailLogRepository.save(log);

            if (result.status() == ApplicationStatus.UNKNOWN) {
                continue;
            }

            // Identify company by domain
            String domain = extractDomain(msg.fromEmail());
            Company company = companyRepository.findByDomain(domain)
                    .orElseGet(() -> companyRepository.save(Company.builder().name(domain).domain(domain).build()));

            // Find matching application for this user and company
            List<Application> apps = applicationRepository.findByUserIdAndFilters(userId, null, company.getId());
            Application targetApp = null;
            if (!apps.isEmpty()) {
                targetApp = apps.get(0); // select most recent matching application
            } else {
                // Auto create new application if status is high confidence APPLIED or ACK
                targetApp = Application.builder()
                        .user(token.getUser())
                        .company(company)
                        .role("Software Engineer (Gmail Detected)")
                        .source(ApplicationSource.GMAIL_DETECTED)
                        .appliedDate(java.time.LocalDate.now())
                        .currentStatus(result.status())
                        .build();
                targetApp = applicationRepository.save(targetApp);
            }

            // Update status and append event
            targetApp.setCurrentStatus(result.status());
            applicationRepository.save(targetApp);

            StatusEvent event = StatusEvent.builder()
                    .application(targetApp)
                    .status(result.status())
                    .sourceEmail(log)
                    .confidenceScore(result.confidence())
                    .build();
            statusEventRepository.save(event);
        }
    }

    private String extractDomain(String email) {
        if (email == null || !email.contains("@")) return "unknown.com";
        return email.substring(email.indexOf("@") + 1).trim();
    }
}
