package com.placementpulse.tracker.repository;

import com.placementpulse.tracker.model.JobPost;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface JobPostRepository extends JpaRepository<JobPost, Long> {

    Optional<JobPost> findBySourcePlatformAndApiUniqueId(String sourcePlatform, String apiUniqueId);

    @Query("SELECT j FROM JobPost j WHERE " +
           "(CAST(:keyword AS String) IS NULL OR LOWER(j.title) LIKE LOWER(CONCAT('%', CAST(:keyword AS String), '%')) " +
           "OR LOWER(j.companyName) LIKE LOWER(CONCAT('%', CAST(:keyword AS String), '%')) " +
           "OR LOWER(j.description) LIKE LOWER(CONCAT('%', CAST(:keyword AS String), '%'))) AND " +
           "(CAST(:location AS String) IS NULL OR LOWER(j.location) LIKE LOWER(CONCAT('%', CAST(:location AS String), '%'))) AND " +
           "(:platform IS NULL OR j.sourcePlatform = :platform) AND " +
           "(:role IS NULL OR j.normalizedRole = :role) AND " +
           "(:jobType IS NULL OR j.jobType = :jobType OR (:jobType = 'Full-time' AND j.jobType IS NULL))")
    Page<JobPost> findByFilters(
            @Param("keyword") String keyword,
            @Param("location") String location,
            @Param("platform") String platform,
            @Param("role") String role,
            @Param("jobType") String jobType,
            Pageable pageable
    );

    @Query("SELECT j FROM JobPost j WHERE LOWER(j.companyName) = LOWER(:companyName) " +
           "AND LOWER(j.title) = LOWER(:title) " +
           "AND j.createdAt >= :sinceDate")
    List<JobPost> findDuplicates(
            @Param("companyName") String companyName,
            @Param("title") String title,
            @Param("sinceDate") LocalDateTime sinceDate
    );
}
