package com.placementpulse.tracker.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NormalizedJob {
    private String title;
    private String companyName;
    private String location;
    private String description;
    private String sourceUrl;
    private String sourcePlatform;
    private String apiUniqueId;
    private String salaryRange;
    private String jobType;
    private LocalDateTime postedDate;
}
