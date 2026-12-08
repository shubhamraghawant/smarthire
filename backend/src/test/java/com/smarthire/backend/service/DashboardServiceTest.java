package com.smarthire.backend.service;

import com.smarthire.backend.dto.DashboardStats;
import com.smarthire.backend.repository.JobApplicationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private JobApplicationRepository applicationRepository;

    @InjectMocks
    private DashboardService dashboardService;

    @Test
    void shouldAggregateAllStatsInSingleQuery() {
        UUID userId = UUID.randomUUID();
        JobApplicationRepository.DashboardStatsProjection projection =
                mock(JobApplicationRepository.DashboardStatsProjection.class);
        when(projection.getTotal()).thenReturn(10L);
        when(projection.getApplied()).thenReturn(4L);
        when(projection.getScreening()).thenReturn(2L);
        when(projection.getInterviewScheduled()).thenReturn(2L);
        when(projection.getOfferReceived()).thenReturn(1L);
        when(projection.getRejected()).thenReturn(1L);
        when(projection.getAvgMatchScore()).thenReturn(76.46);
        when(projection.getAppliedThisWeek()).thenReturn(3L);

        when(applicationRepository.aggregateStatsByUserId(eq(userId), any(Instant.class)))
                .thenReturn(projection);

        DashboardStats result = dashboardService.getStats(userId);

        assertThat(result.getTotal()).isEqualTo(10L);
        assertThat(result.getApplied()).isEqualTo(4L);
        assertThat(result.getScreening()).isEqualTo(2L);
        assertThat(result.getInterviewScheduled()).isEqualTo(2L);
        assertThat(result.getOfferReceived()).isEqualTo(1L);
        assertThat(result.getRejected()).isEqualTo(1L);
        assertThat(result.getAvgMatchScore()).isEqualTo(76.5);
        assertThat(result.getAppliedThisWeek()).isEqualTo(3L);

        verify(applicationRepository).aggregateStatsByUserId(eq(userId), any(Instant.class));
    }

    @Test
    void shouldHandleNullAverageMatchScore() {
        UUID userId = UUID.randomUUID();
        JobApplicationRepository.DashboardStatsProjection projection =
                mock(JobApplicationRepository.DashboardStatsProjection.class);
        when(projection.getAvgMatchScore()).thenReturn(null);
        when(applicationRepository.aggregateStatsByUserId(eq(userId), any(Instant.class)))
                .thenReturn(projection);

        DashboardStats result = dashboardService.getStats(userId);
        assertThat(result.getAvgMatchScore()).isZero();
    }
}
