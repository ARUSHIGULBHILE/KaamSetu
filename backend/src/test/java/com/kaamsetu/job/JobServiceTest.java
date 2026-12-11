package com.kaamsetu.job;

import com.kaamsetu.application.Application;
import com.kaamsetu.application.ApplicationRepository;
import com.kaamsetu.application.ApplicationStatus;
import com.kaamsetu.common.ApiException;
import com.kaamsetu.common.ErrorCode;
import com.kaamsetu.security.CurrentUser;
import com.kaamsetu.user.User;
import com.kaamsetu.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock
    private JobRepository jobRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CurrentUser currentUser;

    @InjectMocks
    private JobService jobService;

    @Test
    void createSetsEmployerIdFromCurrentUserAndStatusOpen() {
        when(currentUser.id()).thenReturn(5L);
        User employer = new User();
        employer.setName("Suresh Deshmukh");
        when(userRepository.findById(5L)).thenReturn(Optional.of(employer));
        when(applicationRepository.countByJobIdAndStatus(any(), eq(ApplicationStatus.ACCEPTED))).thenReturn(0L);
        when(jobRepository.save(any(Job.class))).thenAnswer(invocation -> invocation.getArgument(0));

        JobResponse response = jobService.create(validRequest());

        assertThat(response.employerId()).isEqualTo(5L);
        assertThat(response.employerName()).isEqualTo("Suresh Deshmukh");
        assertThat(response.status()).isEqualTo(JobStatus.OPEN);
        assertThat(response.title()).isEqualTo("Sugarcane Harvesting");
    }

    @Test
    void editByNonOwnerThrowsForbidden() {
        Job job = existingJob(12L, 5L, JobStatus.OPEN);
        when(jobRepository.findById(12L)).thenReturn(Optional.of(job));
        when(currentUser.id()).thenReturn(99L);

        assertThatThrownBy(() -> jobService.update(12L, validRequest()))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.FORBIDDEN);
    }

    @Test
    void editWhenAssignedOrCancelledThrowsInvalidState() {
        when(currentUser.id()).thenReturn(5L);

        Job assignedJob = existingJob(12L, 5L, JobStatus.ASSIGNED);
        when(jobRepository.findById(12L)).thenReturn(Optional.of(assignedJob));
        assertThatThrownBy(() -> jobService.update(12L, validRequest()))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_STATE);

        Job cancelledJob = existingJob(13L, 5L, JobStatus.CANCELLED);
        when(jobRepository.findById(13L)).thenReturn(Optional.of(cancelledJob));
        assertThatThrownBy(() -> jobService.update(13L, validRequest()))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_STATE);
    }

    @Test
    void editMissingJobThrowsNotFound() {
        when(jobRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> jobService.update(999L, validRequest()))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.NOT_FOUND);
    }

    @Test
    void editLoweringWorkersRequiredBelowAcceptedThrowsInvalidState() {
        Job job = existingJob(12L, 5L, JobStatus.OPEN);
        when(jobRepository.findById(12L)).thenReturn(Optional.of(job));
        when(currentUser.id()).thenReturn(5L);
        when(applicationRepository.countByJobIdAndStatus(12L, ApplicationStatus.ACCEPTED)).thenReturn(3L);

        JobRequest lowerRequest = new JobRequest(
                "Sugarcane Harvesting",
                "Need workers for 3-acre plot",
                JobCategory.HARVESTING,
                550,
                WageType.PER_DAY,
                "Pune",
                "Baramati",
                "Malegaon",
                new BigDecimal("18.151200"),
                new BigDecimal("74.576700"),
                LocalDate.now().plusDays(5),
                2
        );

        assertThatThrownBy(() -> jobService.update(12L, lowerRequest))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_STATE);
    }

    @Test
    void cancelOpenSetsCancelledAndRejectsPendingApplications() {
        Job job = existingJob(12L, 5L, JobStatus.OPEN);
        when(jobRepository.findById(12L)).thenReturn(Optional.of(job));
        when(currentUser.id()).thenReturn(5L);
        when(jobRepository.save(any(Job.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(userRepository.findById(5L)).thenReturn(Optional.empty());
        when(applicationRepository.countByJobIdAndStatus(any(), eq(ApplicationStatus.ACCEPTED))).thenReturn(1L);

        Application pending = new Application();
        pending.setJobId(12L);
        pending.setWorkerId(1L);
        pending.setStatus(ApplicationStatus.PENDING);

        Application accepted = new Application();
        accepted.setJobId(12L);
        accepted.setWorkerId(2L);
        accepted.setStatus(ApplicationStatus.ACCEPTED);

        when(applicationRepository.findByJobId(12L)).thenReturn(List.of(pending, accepted));

        JobResponse response = jobService.cancel(12L);

        assertThat(response.status()).isEqualTo(JobStatus.CANCELLED);
        assertThat(pending.getStatus()).isEqualTo(ApplicationStatus.REJECTED);
        assertThat(accepted.getStatus()).isEqualTo(ApplicationStatus.ACCEPTED);
        verify(applicationRepository).save(pending);
    }

    @Test
    void cancelCompletedThrowsInvalidState() {
        Job job = existingJob(12L, 5L, JobStatus.COMPLETED);
        when(jobRepository.findById(12L)).thenReturn(Optional.of(job));
        when(currentUser.id()).thenReturn(5L);

        assertThatThrownBy(() -> jobService.cancel(12L))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_STATE);
    }

    @Test
    void cancelByNonOwnerThrowsForbidden() {
        Job job = existingJob(12L, 5L, JobStatus.OPEN);
        when(jobRepository.findById(12L)).thenReturn(Optional.of(job));
        when(currentUser.id()).thenReturn(99L);

        assertThatThrownBy(() -> jobService.cancel(12L))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.FORBIDDEN);
    }

    @Test
    void myJobsReturnsOnlyCallersJobs() {
        when(currentUser.id()).thenReturn(5L);
        Job job = existingJob(12L, 5L, JobStatus.OPEN);
        when(jobRepository.findByEmployerId(eq(5L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(job)));
        when(userRepository.findById(5L)).thenReturn(Optional.empty());
        when(applicationRepository.countByJobIdAndStatus(any(), eq(ApplicationStatus.ACCEPTED))).thenReturn(0L);

        PagedResponse<JobResponse> page = jobService.getMyJobs(0, 20);

        assertThat(page.content()).hasSize(1);
        assertThat(page.content().get(0).employerId()).isEqualTo(5L);
        assertThat(page.number()).isEqualTo(0);
        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(page.totalPages()).isEqualTo(1);
        verify(jobRepository).findByEmployerId(eq(5L), any(Pageable.class));
    }

    private JobRequest validRequest() {
        return new JobRequest(
                "Sugarcane Harvesting",
                "Need workers for 3-acre plot",
                JobCategory.HARVESTING,
                550,
                WageType.PER_DAY,
                "Pune",
                "Baramati",
                "Malegaon",
                new BigDecimal("18.151200"),
                new BigDecimal("74.576700"),
                LocalDate.now().plusDays(5),
                4
        );
    }

    private Job existingJob(Long id, Long employerId, JobStatus status) {
        Job job = new Job();
        job.setEmployerId(employerId);
        job.setTitle("Sugarcane Harvesting");
        job.setDescription("Need workers for 3-acre plot");
        job.setCategory(JobCategory.HARVESTING);
        job.setWage(550);
        job.setWageType(WageType.PER_DAY);
        job.setDistrict("Pune");
        job.setTaluka("Baramati");
        job.setVillage("Malegaon");
        job.setJobDate(LocalDate.now().plusDays(5));
        job.setWorkersRequired(4);
        job.setStatus(status);
        return job;
    }
}
