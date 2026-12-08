package com.smarthire.backend.service;

import com.smarthire.backend.dto.ApplicationResponse;
import com.smarthire.backend.entity.ApplicationStatus;
import com.smarthire.backend.entity.JobApplication;
import com.smarthire.backend.entity.User;
import com.smarthire.backend.repository.JobApplicationRepository;
import com.smarthire.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private JobApplicationRepository applicationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private MatchScorerService matchScorerService;

    @InjectMocks
    private ApplicationService applicationService;

    @Test
    void updateStatusShouldSkipRedundantSaveWhenUnchanged() {
        UUID userId = UUID.randomUUID();
        UUID appId = UUID.randomUUID();
        User user = User.builder().id(userId).name("Test").email("test@example.com").password("hash").build();
        JobApplication app = JobApplication.builder()
                .id(appId)
                .user(user)
                .companyName("Acme")
                .role("Engineer")
                .status(ApplicationStatus.SCREENING)
                .build();

        when(applicationRepository.findWithUserById(appId)).thenReturn(Optional.of(app));

        ApplicationResponse response = applicationService.updateStatus(appId, userId, ApplicationStatus.SCREENING);

        assertThat(response.getStatus()).isEqualTo(ApplicationStatus.SCREENING);
        verify(applicationRepository, never()).save(any());
    }

    @Test
    void getByIdShouldDenyDifferentUser() {
        UUID ownerId = UUID.randomUUID();
        UUID otherId = UUID.randomUUID();
        UUID appId = UUID.randomUUID();
        User owner = User.builder().id(ownerId).name("Owner").email("owner@example.com").password("hash").build();
        JobApplication app = JobApplication.builder()
                .id(appId)
                .user(owner)
                .companyName("Acme")
                .role("Engineer")
                .status(ApplicationStatus.APPLIED)
                .build();

        when(applicationRepository.findWithUserById(appId)).thenReturn(Optional.of(app));

        assertThatThrownBy(() -> applicationService.getById(appId, otherId))
                .isInstanceOf(AccessDeniedException.class);
    }
}
