package com.kaamsetu.application;

import java.time.LocalDateTime;

// Application response matching docs/api-contract.md.
public record ApplicationResponse(
        Long id,
        Long jobId,
        JobSummaryResponse job,
        ApplicantResponse worker,
        ApplicationStatus status,
        LocalDateTime appliedAt
) {
}
