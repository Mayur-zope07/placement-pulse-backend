package com.placementpulse.tracker.classifier;

import com.placementpulse.tracker.model.ApplicationStatus;

import java.math.BigDecimal;

public interface EmailClassifier {
    
    record ClassificationResult(ApplicationStatus status, BigDecimal confidence) {}

    ClassificationResult classify(String subject, String body);
}
