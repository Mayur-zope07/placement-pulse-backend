package com.placementpulse.tracker.repository;

import com.placementpulse.tracker.model.StatusEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StatusEventRepository extends JpaRepository<StatusEvent, Long> {
    List<StatusEvent> findByApplicationIdOrderByDetectedAtAsc(Long applicationId);
    List<StatusEvent> findByApplicationIdOrderByDetectedAtDesc(Long applicationId);
}
