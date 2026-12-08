package com.smarthire.backend.service;

import com.smarthire.backend.dto.DashboardStats;
import com.smarthire.backend.repository.JobApplicationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final JobApplicationRepository applicationRepository;

    @Transactional(readOnly = true)
    public DashboardStats getStats(UUID userId) {
        Instant weekAgo = Instant.now().minus(7, ChronoUnit.DAYS);
        JobApplicationRepository.DashboardStatsProjection stats =
                applicationRepository.aggregateStatsByUserId(userId, weekAgo);

        if (stats == null) {
            return DashboardStats.builder().build();
        }

        Double avgScoreRaw = stats.getAvgMatchScore();
        double avgMatchScore = avgScoreRaw != null ? Math.round(avgScoreRaw * 10.0) / 10.0 : 0.0;

        return DashboardStats.builder()
                .total(stats.getTotal())
                .applied(stats.getApplied())
                .screening(stats.getScreening())
                .interviewScheduled(stats.getInterviewScheduled())
                .offerReceived(stats.getOfferReceived())
                .rejected(stats.getRejected())
                .avgMatchScore(avgMatchScore)
                .appliedThisWeek(stats.getAppliedThisWeek())
                .build();
    }
}
