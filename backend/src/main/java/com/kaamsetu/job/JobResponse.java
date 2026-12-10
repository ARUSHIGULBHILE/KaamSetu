package com.kaamsetu.job;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

// Job response matching docs/api-contract.md.
public record JobResponse(
        Long id,
        Long employerId,
        String employerName,
        String title,
        String description,
        JobCategory category,
        int wage,
        WageType wageType,
        String district,
        String taluka,
        String village,
        BigDecimal latitude,
        BigDecimal longitude,
        LocalDate jobDate,
        int workersRequired,
        long acceptedCount,
        JobStatus status,
        LocalDateTime createdAt
) {

    public static JobResponse from(Job job, String employerName, long acceptedCount) {
        return new JobResponse(
                job.getId(),
                job.getEmployerId(),
                employerName,
                job.getTitle(),
                job.getDescription(),
                job.getCategory(),
                job.getWage(),
                job.getWageType(),
                job.getDistrict(),
                job.getTaluka(),
                job.getVillage(),
                job.getLatitude(),
                job.getLongitude(),
                job.getJobDate(),
                job.getWorkersRequired(),
                acceptedCount,
                job.getStatus(),
                job.getCreatedAt()
        );
    }
}
