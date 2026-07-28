package com.placementpulse.tracker.repository;

import com.placementpulse.tracker.model.Application;
import com.placementpulse.tracker.model.ApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ApplicationRepository extends JpaRepository<Application, Long> {
    
    List<Application> findByUserId(Long userId);
    
    @Query("SELECT a FROM Application a WHERE a.user.id = :userId AND " +
           "(:status IS NULL OR a.currentStatus = :status) AND " +
           "(:companyId IS NULL OR a.company.id = :companyId)")
    List<Application> findByUserIdAndFilters(
            @Param("userId") Long userId,
            @Param("status") ApplicationStatus status,
            @Param("companyId") Long companyId
    );
    
    Optional<Application> findByIdAndUserId(Long id, Long userId);
}
