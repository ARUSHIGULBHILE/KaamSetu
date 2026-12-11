package com.kaamsetu.application;

import com.kaamsetu.common.ApiException;
import com.kaamsetu.common.ErrorCode;
import com.kaamsetu.job.Job;
import com.kaamsetu.job.JobRepository;
import com.kaamsetu.job.JobStatus;
import com.kaamsetu.job.PagedResponse;
import com.kaamsetu.security.CurrentUser;
import com.kaamsetu.user.RatingProvider;
import com.kaamsetu.user.User;
import com.kaamsetu.user.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

// Business logic for applying, withdrawing, listing, and accepting/rejecting job applications.
@Service
public class ApplicationService {

    static final String DELETED_USER_NAME = "Deleted User";
    private static final int MAX_PAGE_SIZE = 50;

    private final ApplicationRepository applicationRepository;
    private final JobRepository jobRepository;
    private final UserRepository userRepository;
    private final RatingProvider ratingProvider;
    private final CurrentUser currentUser;

    public ApplicationService(
            ApplicationRepository applicationRepository,
            JobRepository jobRepository,
            UserRepository userRepository,
            RatingProvider ratingProvider,
            CurrentUser currentUser) {
        this.applicationRepository = applicationRepository;
        this.jobRepository = jobRepository;
        this.userRepository = userRepository;
        this.ratingProvider = ratingProvider;
        this.currentUser = currentUser;
    }

    // Worker applies to an OPEN, non-past job; duplicate applications return ALREADY_APPLIED.
    @Transactional
    public ApplicationResponse apply(Long jobId) {
        Long workerId = currentUser.id();
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "Job not found"));

        if (job.getStatus() != JobStatus.OPEN || job.getJobDate().isBefore(LocalDate.now())) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Job is not open for applications");
        }
        if (applicationRepository.existsByJobIdAndWorkerId(jobId, workerId)) {
            throw new ApiException(ErrorCode.ALREADY_APPLIED, "You have already applied to this job");
        }

        Application application = new Application();
        application.setJobId(jobId);
        application.setWorkerId(workerId);
        application.setStatus(ApplicationStatus.PENDING);

        try {
            Application saved = applicationRepository.save(application);
            return toResponse(saved, job);
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(ErrorCode.ALREADY_APPLIED, "You have already applied to this job");
        }
    }

    // Worker withdraws a PENDING or ACCEPTED application; reopens an ASSIGNED job if date has not passed.
    @Transactional
    public ApplicationResponse withdraw(Long applicationId) {
        Application application = findApplicationOrThrow(applicationId);
        if (!application.getWorkerId().equals(currentUser.id())) {
            throw new ApiException(ErrorCode.FORBIDDEN, "You do not own this application");
        }
        if (application.getStatus() != ApplicationStatus.PENDING
                && application.getStatus() != ApplicationStatus.ACCEPTED) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Only PENDING or ACCEPTED applications can be withdrawn");
        }

        boolean wasAccepted = application.getStatus() == ApplicationStatus.ACCEPTED;
        application.setStatus(ApplicationStatus.WITHDRAWN);
        Application saved = applicationRepository.save(application);

        Job job = jobRepository.findByIdForUpdate(application.getJobId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "Job not found"));

        if (wasAccepted
                && job.getStatus() == JobStatus.ASSIGNED
                && !job.getJobDate().isBefore(LocalDate.now())) {
            job.setStatus(JobStatus.OPEN);
            job = jobRepository.save(job);
        }

        return toResponse(saved, job);
    }

    // Job owner views paged applicants for their job.
    @Transactional(readOnly = true)
    public PagedResponse<ApplicationResponse> getJobApplications(Long jobId, int page, int size) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "Job not found"));
        if (!job.getEmployerId().equals(currentUser.id())) {
            throw new ApiException(ErrorCode.FORBIDDEN, "You do not own this job");
        }

        Pageable pageable = pageableNewestFirst(page, size);
        return PagedResponse.from(
                applicationRepository.findByJobId(jobId, pageable).map(app -> toResponse(app, job))
        );
    }

    // Worker views their own applications, newest first.
    @Transactional(readOnly = true)
    public PagedResponse<ApplicationResponse> getMyApplications(int page, int size) {
        Pageable pageable = pageableNewestFirst(page, size);
        return PagedResponse.from(
                applicationRepository.findByWorkerId(currentUser.id(), pageable)
                        .map(app -> toResponse(app, loadJobOrThrow(app.getJobId())))
        );
    }

    // Job owner accepts or rejects a PENDING application inside a pessimistic-locked transaction.
    @Transactional
    public ApplicationResponse updateStatus(Long applicationId, UpdateApplicationStatusRequest request) {
        ApplicationStatus targetStatus = parseDecisionStatus(request.status());
        Application application = findApplicationOrThrow(applicationId);

        // Lock the job row before checking capacity or modifying statuses.
        Job job = jobRepository.findByIdForUpdate(application.getJobId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "Job not found"));

        if (!job.getEmployerId().equals(currentUser.id())) {
            throw new ApiException(ErrorCode.FORBIDDEN, "You do not own this job");
        }
        if (application.getStatus() != ApplicationStatus.PENDING) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Only PENDING applications can be updated");
        }

        if (targetStatus == ApplicationStatus.REJECTED) {
            application.setStatus(ApplicationStatus.REJECTED);
            Application saved = applicationRepository.save(application);
            return toResponse(saved, job);
        }

        if (job.getStatus() != JobStatus.OPEN) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Job must be OPEN to accept applications");
        }

        long acceptedCount = applicationRepository.countByJobIdAndStatus(job.getId(), ApplicationStatus.ACCEPTED);
        if (acceptedCount >= job.getWorkersRequired()) {
            throw new ApiException(ErrorCode.JOB_FULL, "No remaining worker slots for this job");
        }

        application.setStatus(ApplicationStatus.ACCEPTED);
        Application saved = applicationRepository.save(application);

        if (acceptedCount + 1 >= job.getWorkersRequired()) {
            job.setStatus(JobStatus.ASSIGNED);
            job = jobRepository.save(job);
        }

        return toResponse(saved, job);
    }

    static ApplicationStatus parseDecisionStatus(String rawStatus) {
        if (rawStatus == null || rawStatus.isBlank()) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "Status must be ACCEPTED or REJECTED");
        }
        String normalized = rawStatus.trim();
        if ("ACCEPTED".equals(normalized)) {
            return ApplicationStatus.ACCEPTED;
        }
        if ("REJECTED".equals(normalized)) {
            return ApplicationStatus.REJECTED;
        }
        throw new ApiException(ErrorCode.VALIDATION_FAILED, "Status must be ACCEPTED or REJECTED");
    }

    private Application findApplicationOrThrow(Long applicationId) {
        return applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "Application not found"));
    }

    private Job loadJobOrThrow(Long jobId) {
        return jobRepository.findById(jobId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "Job not found"));
    }

    private Pageable pageableNewestFirst(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(MAX_PAGE_SIZE, Math.max(1, size));
        return PageRequest.of(
                safePage,
                safeSize,
                Sort.by(Sort.Order.desc("appliedAt"), Sort.Order.desc("id"))
        );
    }

    private ApplicationResponse toResponse(Application application, Job job) {
        User employer = userRepository.findById(job.getEmployerId()).orElse(null);
        User worker = userRepository.findById(application.getWorkerId()).orElse(null);
        RatingProvider.RatingSummary workerRating = ratingProvider.getRatingForUser(application.getWorkerId());

        return new ApplicationResponse(
                application.getId(),
                application.getJobId(),
                JobSummaryResponse.from(job, employer, application.getStatus()),
                ApplicantResponse.from(application.getWorkerId(), worker, workerRating, application.getStatus()),
                application.getStatus(),
                application.getAppliedAt()
        );
    }
}
