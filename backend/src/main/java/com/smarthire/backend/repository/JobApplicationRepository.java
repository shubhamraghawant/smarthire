package com.smarthire.backend.repository;

import com.smarthire.backend.entity.ApplicationStatus;
import com.smarthire.backend.entity.JobApplication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface JobApplicationRepository extends JpaRepository<JobApplication, UUID> {

    interface DashboardStatsProjection {
        long getTotal();
        long getApplied();
        long getScreening();
        long getInterviewScheduled();
        long getOfferReceived();
        long getRejected();
        Double getAvgMatchScore();
        long getAppliedThisWeek();
    }

    @EntityGraph(attributePaths = "user")
    Optional<JobApplication> findWithUserById(UUID id);

    @EntityGraph(attributePaths = "user")
    Page<JobApplication> findByUserId(UUID userId, Pageable pageable);

    @EntityGraph(attributePaths = "user")
    Page<JobApplication> findByUserIdAndStatus(UUID userId, ApplicationStatus status, Pageable pageable);

    long countByUserId(UUID userId);

    long countByUserIdAndStatus(UUID userId, ApplicationStatus status);

    @Query("SELECT AVG(j.matchScore) FROM JobApplication j WHERE j.user.id = :userId AND j.matchScore IS NOT NULL")
    Double avgMatchScoreByUserId(@Param("userId") UUID userId);

    @Query("SELECT COUNT(j) FROM JobApplication j WHERE j.user.id = :userId AND j.createdAt >= :since")
    long countByUserIdAndCreatedAtAfter(@Param("userId") UUID userId, @Param("since") Instant since);

    @Query("""
            SELECT COUNT(j) AS total,
                   COALESCE(SUM(CASE WHEN j.status = com.smarthire.backend.entity.ApplicationStatus.APPLIED THEN 1L ELSE 0L END), 0L) AS applied,
                   COALESCE(SUM(CASE WHEN j.status = com.smarthire.backend.entity.ApplicationStatus.SCREENING THEN 1L ELSE 0L END), 0L) AS screening,
                   COALESCE(SUM(CASE WHEN j.status = com.smarthire.backend.entity.ApplicationStatus.INTERVIEW_SCHEDULED THEN 1L ELSE 0L END), 0L) AS interviewScheduled,
                   COALESCE(SUM(CASE WHEN j.status = com.smarthire.backend.entity.ApplicationStatus.OFFER_RECEIVED THEN 1L ELSE 0L END), 0L) AS offerReceived,
                   COALESCE(SUM(CASE WHEN j.status = com.smarthire.backend.entity.ApplicationStatus.REJECTED THEN 1L ELSE 0L END), 0L) AS rejected,
                   AVG(j.matchScore) AS avgMatchScore,
                   COALESCE(SUM(CASE WHEN j.createdAt >= :since THEN 1L ELSE 0L END), 0L) AS appliedThisWeek
            FROM JobApplication j
            WHERE j.user.id = :userId
            """)
    DashboardStatsProjection aggregateStatsByUserId(@Param("userId") UUID userId, @Param("since") Instant since);
}
