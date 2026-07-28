package com.placementpulse.tracker.classifier;

import com.placementpulse.tracker.model.ApplicationStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Locale;

@Component
public class RuleBasedEmailClassifier implements EmailClassifier {

    @Override
    public ClassificationResult classify(String subject, String body) {
        if (subject == null) subject = "";
        if (body == null) body = "";

        String combined = (subject + " " + body).toLowerCase(Locale.ROOT);

        if (combined.contains("regret to inform") || combined.contains("thank you for your interest but") || combined.contains("not moving forward")) {
            return new ClassificationResult(ApplicationStatus.REJECTED, new BigDecimal("0.950"));
        }

        if (combined.contains("schedule your interview") || combined.contains("interview invite") || combined.contains("invitation to interview") || combined.contains("schedule a call")) {
            return new ClassificationResult(ApplicationStatus.INTERVIEW, new BigDecimal("0.900"));
        }

        if (combined.contains("offer letter") || combined.contains("pleased to offer") || combined.contains("congratulations! offer")) {
            return new ClassificationResult(ApplicationStatus.OFFER, new BigDecimal("0.950"));
        }

        if (combined.contains("application received") || combined.contains("thank you for applying") || combined.contains("your application to")) {
            return new ClassificationResult(ApplicationStatus.ACK, new BigDecimal("0.850"));
        }

        if (combined.contains("apply") || combined.contains("submitted application")) {
            return new ClassificationResult(ApplicationStatus.APPLIED, new BigDecimal("0.700"));
        }

        return new ClassificationResult(ApplicationStatus.UNKNOWN, new BigDecimal("1.000"));
    }
}
