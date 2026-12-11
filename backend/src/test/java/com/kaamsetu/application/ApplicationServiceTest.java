package com.kaamsetu.application;

import com.kaamsetu.common.ApiException;
import com.kaamsetu.common.ErrorCode;
import com.kaamsetu.job.Job;
import com.kaamsetu.job.JobCategory;
import com.kaamsetu.job.JobRepository;
import com.kaamsetu.job.JobStatus;
import com.kaamsetu.job.PagedResponse;
import com.kaamsetu.job.WageType;
import com.kaamsetu.security.CurrentUser;
import com.kaamsetu.user.RatingProvider;
import com.kaamsetu.user.Role;
import com.kaamsetu.user.User;
import com.kaamsetu.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private JobRepository jobRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RatingProvider ratingProvider;

    @Mock
    private CurrentUser currentUser;

    @InjectMocks
    private ApplicationService applicationService;

    @Test
    void applySuccessCreatesPendingApplication() {
        when(currentUser.id()).thenReturn(1L);
        Job job = job(12L, 5L, JobStatus.OPEN, 3);
        when(jobRepository.findById(12L)).thenReturn(Optional.of(job));
        when(applicationRepository.existsByJobIdAndWorkerId(12L, 1L)).thenReturn(false);
        when(applicationRepository.save(any(Application.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findById(5L)).thenReturn(Optional.of(user("Suresh", "9876500001", Role.EMPLOYER)));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user("Ramesh", "9876543210", Role.WORKER)));
        when(ratingProvider.getRatingForUser(1L)).thenReturn(new RatingProvider.RatingSummary(4.5, 4));

        ApplicationResponse response = applicationService.apply(12L);

        assertThat(response.status()).isEqualTo(ApplicationStatus.PENDING);
        assertThat(response.jobId()).isEqualTo(12L);
        assertThat(response.worker().phone()).isNull();
        assertThat(response.job().employerPhone()).isNull();
    }

    @Test
    void applyToNonOpenJobThrowsInvalidState() {
        when(currentUser.id()).thenReturn(1L);
        Job job = job(12L, 5L, JobStatus.ASSIGNED, 1);
        when(jobRepository.findById(12L)).thenReturn(Optional.of(job));

        assertThatThrownBy(() -> applicationService.apply(12L))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_STATE);
    }

    @Test
    void applyTwiceThrowsAlreadyApplied() {
        when(currentUser.id()).thenReturn(1L);
        Job job = job(12L, 5L, JobStatus.OPEN, 3);
        when(jobRepository.findById(12L)).thenReturn(Optional.of(job));
        when(applicationRepository.existsByJobIdAndWorkerId(12L, 1L)).thenReturn(true);

        assertThatThrownBy(() -> applicationService.apply(12L))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.ALREADY_APPLIED);
    }

    @Test
    void reapplyAfterWithdrawThrowsAlreadyApplied() {
        when(currentUser.id()).thenReturn(1L);
        Job job = job(12L, 5L, JobStatus.OPEN, 3);
        when(jobRepository.findById(12L)).thenReturn(Optional.of(job));
        when(applicationRepository.existsByJobIdAndWorkerId(12L, 1L)).thenReturn(true);

        assertThatThrownBy(() -> applicationService.apply(12L))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.ALREADY_APPLIED);
    }

    @Test
    void withdrawByAnotherWorkerThrowsForbidden() {
        Application app = application(42L, 12L, 1L, ApplicationStatus.PENDING);
        when(applicationRepository.findById(42L)).thenReturn(Optional.of(app));
        when(currentUser.id()).thenReturn(99L);

        assertThatThrownBy(() -> applicationService.withdraw(42L))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.FORBIDDEN);
    }

    @Test
    void withdrawingAcceptedApplicationReopensAssignedJob() {
        Application app = application(42L, 12L, 1L, ApplicationStatus.ACCEPTED);
        Job assignedJob = job(12L, 5L, JobStatus.ASSIGNED, 1);
        when(applicationRepository.findById(42L)).thenReturn(Optional.of(app));
        when(currentUser.id()).thenReturn(1L);
        when(applicationRepository.save(any(Application.class))).thenAnswer(inv -> inv.getArgument(0));
        when(jobRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(assignedJob));
        when(jobRepository.save(any(Job.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findById(any())).thenReturn(Optional.empty());
        when(ratingProvider.getRatingForUser(1L)).thenReturn(new RatingProvider.RatingSummary(0.0, 0));

        ApplicationResponse response = applicationService.withdraw(42L);

        assertThat(response.status()).isEqualTo(ApplicationStatus.WITHDRAWN);
        assertThat(assignedJob.getStatus()).isEqualTo(JobStatus.OPEN);
        assertThat(response.job().status()).isEqualTo(JobStatus.OPEN);
    }

    @Test
    void applicantsListByNonOwnerThrowsForbidden() {
        Job job = job(12L, 5L, JobStatus.OPEN, 3);
        when(jobRepository.findById(12L)).thenReturn(Optional.of(job));
        when(currentUser.id()).thenReturn(99L);

        assertThatThrownBy(() -> applicationService.getJobApplications(12L, 0, 20))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.FORBIDDEN);
    }

    @Test
    void applicantsListHidesPhoneUnlessAccepted() {
        Job job = job(12L, 5L, JobStatus.OPEN, 3);
        when(jobRepository.findById(12L)).thenReturn(Optional.of(job));
        when(currentUser.id()).thenReturn(5L);

        Application pending = application(41L, 12L, 1L, ApplicationStatus.PENDING);
        Application accepted = application(42L, 12L, 2L, ApplicationStatus.ACCEPTED);
        when(applicationRepository.findByJobId(eq(12L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(pending, accepted)));

        when(userRepository.findById(5L)).thenReturn(Optional.of(user("Suresh", "9876500001", Role.EMPLOYER)));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user("Ramesh", "9876543210", Role.WORKER)));
        when(userRepository.findById(2L)).thenReturn(Optional.of(user("Ganesh", "9876543211", Role.WORKER)));
        when(ratingProvider.getRatingForUser(any())).thenReturn(new RatingProvider.RatingSummary(4.0, 2));

        PagedResponse<ApplicationResponse> result = applicationService.getJobApplications(12L, 0, 20);

        assertThat(result.content().get(0).worker().phone()).isNull();
        assertThat(result.content().get(0).job().employerPhone()).isNull();
        assertThat(result.content().get(1).worker().phone()).isEqualTo("9876543211");
        assertThat(result.content().get(1).job().employerPhone()).isEqualTo("9876500001");
    }

    @Test
    void deletedUserShowsPlaceholderNameAndNoPhone() {
        Job job = job(12L, 5L, JobStatus.OPEN, 3);
        when(jobRepository.findById(12L)).thenReturn(Optional.of(job));
        when(currentUser.id()).thenReturn(5L);

        Application accepted = application(42L, 12L, 1L, ApplicationStatus.ACCEPTED);
        when(applicationRepository.findByJobId(eq(12L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(accepted)));

        User deletedWorker = user("Real Name", "9999999999", Role.WORKER);
        deletedWorker.setDeletedAt(LocalDateTime.now());
        when(userRepository.findById(5L)).thenReturn(Optional.of(user("Suresh", "9876500001", Role.EMPLOYER)));
        when(userRepository.findById(1L)).thenReturn(Optional.of(deletedWorker));
        when(ratingProvider.getRatingForUser(1L)).thenReturn(new RatingProvider.RatingSummary(0.0, 0));

        PagedResponse<ApplicationResponse> result = applicationService.getJobApplications(12L, 0, 20);

        assertThat(result.content().get(0).worker().name()).isEqualTo("Deleted User");
        assertThat(result.content().get(0).worker().phone()).isNull();
    }

    @Test
    void acceptByNonOwnerThrowsForbidden() {
        Application app = application(42L, 12L, 1L, ApplicationStatus.PENDING);
        Job job = job(12L, 5L, JobStatus.OPEN, 3);
        when(applicationRepository.findById(42L)).thenReturn(Optional.of(app));
        when(jobRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(job));
        when(currentUser.id()).thenReturn(99L);

        assertThatThrownBy(() -> applicationService.updateStatus(42L, new UpdateApplicationStatusRequest("ACCEPTED")))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.FORBIDDEN);
    }

    @Test
    void acceptWhenFullThrowsJobFullAfterLockingJob() {
        Application app = application(42L, 12L, 1L, ApplicationStatus.PENDING);
        Job job = job(12L, 5L, JobStatus.OPEN, 2);
        when(applicationRepository.findById(42L)).thenReturn(Optional.of(app));
        when(jobRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(job));
        when(currentUser.id()).thenReturn(5L);
        when(applicationRepository.countByJobIdAndStatus(12L, ApplicationStatus.ACCEPTED)).thenReturn(2L);

        assertThatThrownBy(() -> applicationService.updateStatus(42L, new UpdateApplicationStatusRequest("ACCEPTED")))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.JOB_FULL);

        InOrder order = inOrder(jobRepository, applicationRepository);
        order.verify(jobRepository).findByIdForUpdate(12L);
        order.verify(applicationRepository).countByJobIdAndStatus(12L, ApplicationStatus.ACCEPTED);
    }

    @Test
    void lastAcceptSetsJobStatusToAssigned() {
        Application app = application(42L, 12L, 1L, ApplicationStatus.PENDING);
        Job job = job(12L, 5L, JobStatus.OPEN, 2);
        when(applicationRepository.findById(42L)).thenReturn(Optional.of(app));
        when(jobRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(job));
        when(currentUser.id()).thenReturn(5L);
        when(applicationRepository.countByJobIdAndStatus(12L, ApplicationStatus.ACCEPTED)).thenReturn(1L);
        when(applicationRepository.save(any(Application.class))).thenAnswer(inv -> inv.getArgument(0));
        when(jobRepository.save(any(Job.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findById(any())).thenReturn(Optional.empty());
        when(ratingProvider.getRatingForUser(1L)).thenReturn(new RatingProvider.RatingSummary(0.0, 0));

        ApplicationResponse response = applicationService.updateStatus(42L, new UpdateApplicationStatusRequest("ACCEPTED"));

        assertThat(response.status()).isEqualTo(ApplicationStatus.ACCEPTED);
        assertThat(job.getStatus()).isEqualTo(JobStatus.ASSIGNED);
        assertThat(response.job().status()).isEqualTo(JobStatus.ASSIGNED);
    }

    @Test
    void rejectAcceptedApplicationThrowsInvalidState() {
        Application app = application(42L, 12L, 1L, ApplicationStatus.ACCEPTED);
        Job job = job(12L, 5L, JobStatus.OPEN, 2);
        when(applicationRepository.findById(42L)).thenReturn(Optional.of(app));
        when(jobRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(job));
        when(currentUser.id()).thenReturn(5L);

        assertThatThrownBy(() -> applicationService.updateStatus(42L, new UpdateApplicationStatusRequest("REJECTED")))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_STATE);
    }

    @Test
    void acceptNonPendingApplicationThrowsInvalidState() {
        Application app = application(42L, 12L, 1L, ApplicationStatus.WITHDRAWN);
        Job job = job(12L, 5L, JobStatus.OPEN, 2);
        when(applicationRepository.findById(42L)).thenReturn(Optional.of(app));
        when(jobRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(job));
        when(currentUser.id()).thenReturn(5L);

        assertThatThrownBy(() -> applicationService.updateStatus(42L, new UpdateApplicationStatusRequest("ACCEPTED")))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_STATE);
    }

    private Job job(Long id, Long employerId, JobStatus status, int workersRequired) {
        Job job = new Job();
        setField(job, "id", id);
        job.setEmployerId(employerId);
        job.setTitle("Sugarcane Harvesting");
        job.setDescription("Need workers");
        job.setCategory(JobCategory.HARVESTING);
        job.setWage(550);
        job.setWageType(WageType.PER_DAY);
        job.setDistrict("Pune");
        job.setTaluka("Baramati");
        job.setVillage("Malegaon");
        job.setJobDate(LocalDate.now().plusDays(5));
        job.setWorkersRequired(workersRequired);
        job.setStatus(status);
        return job;
    }

    private Application application(Long id, Long jobId, Long workerId, ApplicationStatus status) {
        Application app = new Application();
        setField(app, "id", id);
        app.setJobId(jobId);
        app.setWorkerId(workerId);
        app.setStatus(status);
        return app;
    }

    private User user(String name, String phone, Role role) {
        User user = new User();
        user.setName(name);
        user.setPhone(phone);
        user.setRole(role);
        user.setDistrict("Pune");
        user.setTaluka("Baramati");
        user.setVillage("Malegaon");
        return user;
    }

    private void setField(Object target, String name, Object value) {
        try {
            var field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException ex) {
            throw new RuntimeException(ex);
        }
    }
}
