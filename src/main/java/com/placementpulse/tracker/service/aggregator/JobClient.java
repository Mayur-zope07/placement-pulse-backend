package com.placementpulse.tracker.service.aggregator;

import com.placementpulse.tracker.dto.NormalizedJob;
import java.util.List;

public interface JobClient {
    List<NormalizedJob> fetchJobs(String keyword, int limit);
    String getPlatformName();
}
