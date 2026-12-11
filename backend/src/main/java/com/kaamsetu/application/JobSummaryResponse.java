package com.kaamsetu.application;

import com.kaamsetu.job.Job;
import com.kaamsetu.job.JobCategory;
import com.kaamsetu.job.JobStatus;
import com.kaamsetu.job.WageType;
import com.kaamsetu.user.User;

import java.time.LocalDate;

// Job summary included inside ApplicationResponse, exposing employerPhone only when ACCEPTED.
public record JobSummaryResponse(
        Long id,
        Long employerId,
        String employerName,
        String employerPhone,
        String title,
        JobCategory category,
        int wage,
        WageType wageType,
        String district,
        String taluka,
        String village,
        LocalDate jobDate,
        JobStatus status
) {

    public static JobSummaryResponse from(Job job, User employer, ApplicationStatus applicationStatus) {
        boolean deleted = employer == null || employer.getDeletedAt() != null;
        String employerName = deleted ? ApplicationService.DELETED_USER_NAME : employer.getName();
        String employerPhone = (!deleted && applicationStatus == ApplicationStatus.ACCEPTED)
                ? employer.getPhone()
                : null;
        return new JobSummaryResponse(
                job.getId(),
                job.getEmployerId(),
                employerName,
                employerPhone,
                job.getTitle(),
                job.getCategory(),
                job.getWage(),
                job.getWageType(),
                job.getDistrict(),
                job.getTaluka(),
                job.getVillage(),
                job.getJobDate(),
                job.getStatus()
        );
    }
}
