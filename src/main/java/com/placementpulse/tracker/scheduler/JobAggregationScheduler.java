package com.placementpulse.tracker.scheduler;

import com.placementpulse.tracker.service.JobAggregatorService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JobAggregationScheduler {

    private static final Logger log = LoggerFactory.getLogger(JobAggregationScheduler.class);
    private final JobAggregatorService jobAggregatorService;

    @Scheduled(cron = "${app.jobs.sync-cron:0 0 */12 * * *}")
    public void scheduleJobSync() {
        log.info("Scheduled task triggered: Syncing job postings.");
        try {
            jobAggregatorService.syncJobs("developer", 15);
            log.info("Scheduled job sync finished successfully.");
        } catch (Exception e) {
            log.error("Error running scheduled job sync: {}", e.getMessage(), e);
        }
    }
}
