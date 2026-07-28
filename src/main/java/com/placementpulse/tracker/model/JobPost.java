package com.placementpulse.tracker.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "job_posts", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"source_platform", "api_unique_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JobPost {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(name = "company_name", nullable = false)
    private String companyName;

    private String location;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "source_url", nullable = false, columnDefinition = "TEXT")
    private String sourceUrl;

    @Column(name = "source_platform", nullable = false, length = 80)
    private String sourcePlatform;

    @Column(name = "api_unique_id", nullable = false, length = 150)
    private String apiUniqueId;

    @Column(name = "salary_range", length = 100)
    private String salaryRange;

    @Column(name = "posted_date")
    private LocalDateTime postedDate;

    @Column(name = "normalized_role", length = 150)
    private String normalizedRole;

    @Column(name = "job_type", length = 50)
    private String jobType;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
