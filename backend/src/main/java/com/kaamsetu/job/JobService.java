package com.kaamsetu.job;

import com.kaamsetu.application.Application;
import com.kaamsetu.application.ApplicationRepository;
import com.kaamsetu.application.ApplicationStatus;
import com.kaamsetu.common.ApiException;
import com.kaamsetu.common.ErrorCode;
import com.kaamsetu.security.CurrentUser;
import com.kaamsetu.user.User;
import com.kaamsetu.user.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

// Business logic for creating, editing, cancelling, and viewing jobs.
@Service
public class JobService {

    private static final int MAX_PAGE_SIZE = 50;

    private final JobRepository jobRepository;
    private final ApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final CurrentUser currentUser;

    public JobService(
            JobRepository jobRepository,
            ApplicationRepository applicationRepository,
            UserRepository userRepository,
            CurrentUser currentUser) {
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
        this.userRepository = userRepository;
        this.currentUser = currentUser;
    }

    // Create a new job owned by the authenticated employer.
    @Transactional
    public JobResponse create(JobRequest request) {
        Job job = new Job();
        job.setEmployerId(currentUser.id());
        applyFields(job, request);
        job.setStatus(JobStatus.OPEN);

        Job saved = jobRepository.save(job);
        return toResponse(saved);
    }

    // Edit an existing job. Only the owner may edit, and only while OPEN.
    @Transactional
    public JobResponse update(Long id, JobRequest request) {
        Job job = findJobOrThrow(id);
        requireOwner(job);
        if (job.getStatus() != JobStatus.OPEN) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Only OPEN jobs can be edited");
        }
        long acceptedCount = applicationRepository.countByJobIdAndStatus(id, ApplicationStatus.ACCEPTED);
        if (request.workersRequired() < acceptedCount) {
            throw new ApiException(ErrorCode.INVALID_STATE, "workersRequired cannot be less than accepted applications");
        }

        applyFields(job, request);
        Job saved = jobRepository.save(job);
        return toResponse(saved);
    }

    // Cancel an OPEN or ASSIGNED job and reject any remaining PENDING applications.
    @Transactional
    public JobResponse cancel(Long id) {
        Job job = findJobOrThrow(id);
        requireOwner(job);
        if (job.getStatus() != JobStatus.OPEN && job.getStatus() != JobStatus.ASSIGNED) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Only OPEN or ASSIGNED jobs can be cancelled");
        }

        job.setStatus(JobStatus.CANCELLED);
        Job saved = jobRepository.save(job);

        List<Application> applications = applicationRepository.findByJobId(id);
        for (Application application : applications) {
            if (application.getStatus() == ApplicationStatus.PENDING) {
                application.setStatus(ApplicationStatus.REJECTED);
                applicationRepository.save(application);
            }
        }

        return toResponse(saved);
    }

    // Fetch a single job by id for any logged-in user.
    @Transactional(readOnly = true)
    public JobResponse getById(Long id) {
        Job job = findJobOrThrow(id);
        return toResponse(job);
    }

    // Search open, non-past jobs with optional filters, newest first.
    @Transactional(readOnly = true)
    public PagedResponse<JobResponse> search(
            String category,
            String district,
            String taluka,
            LocalDate dateFrom,
            Integer minWage,
            String q,
            int page,
            int size) {
        JobCategory parsedCategory = parseCategory(category);
        Pageable pageable = pageableNewestFirst(page, size);
        Specification<Job> spec = JobSpecifications.openJobs(parsedCategory, district, taluka, dateFrom, minWage, q);

        return PagedResponse.from(
                jobRepository.findAll(spec, pageable).map(this::toResponse)
        );
    }

    // Fetch the authenticated employer's own jobs, newest first.
    @Transactional(readOnly = true)
    public PagedResponse<JobResponse> getMyJobs(int page, int size) {
        Pageable pageable = pageableNewestFirst(page, size);

        return PagedResponse.from(
                jobRepository.findByEmployerId(currentUser.id(), pageable).map(this::toResponse)
        );
    }

    private Pageable pageableNewestFirst(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(MAX_PAGE_SIZE, Math.max(1, size));
        return PageRequest.of(
                safePage,
                safeSize,
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))
        );
    }

    static JobCategory parseCategory(String category) {
        if (category == null || category.isBlank()) {
            return null;
        }
        try {
            return JobCategory.valueOf(category.trim());
        } catch (IllegalArgumentException ex) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "Invalid job category");
        }
    }

    private Job findJobOrThrow(Long id) {
        return jobRepository.findById(id)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "Job not found"));
    }

    private void requireOwner(Job job) {
        if (!job.getEmployerId().equals(currentUser.id())) {
            throw new ApiException(ErrorCode.FORBIDDEN, "You do not own this job");
        }
    }

    private void applyFields(Job job, JobRequest request) {
        job.setTitle(request.title());
        job.setDescription(request.description());
        job.setCategory(request.category());
        job.setWage(request.wage());
        job.setWageType(request.wageType());
        job.setDistrict(request.district());
        job.setTaluka(request.taluka());
        job.setVillage(request.village());
        job.setLatitude(request.latitude());
        job.setLongitude(request.longitude());
        job.setJobDate(request.jobDate());
        job.setWorkersRequired(request.workersRequired());
    }

    private JobResponse toResponse(Job job) {
        String employerName = userRepository.findById(job.getEmployerId())
                .map(User::getName)
                .orElse("");
        long acceptedCount = applicationRepository.countByJobIdAndStatus(job.getId(), ApplicationStatus.ACCEPTED);
        return JobResponse.from(job, employerName, acceptedCount);
    }
}
