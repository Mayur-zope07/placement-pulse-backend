package com.placementpulse.tracker.repository;

import com.placementpulse.tracker.model.EmailLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EmailLogRepository extends JpaRepository<EmailLog, Long> {
    boolean existsByGmailMessageId(String gmailMessageId);
    Optional<EmailLog> findByGmailMessageId(String gmailMessageId);
}
