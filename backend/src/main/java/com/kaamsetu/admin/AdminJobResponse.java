package com.kaamsetu.admin;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

// Job shape returned on GET /api/admin/jobs and POST /api/admin/jobs/{id}/remove per docs/api-contract.md.
public record AdminJobResponse(
        Long id,
        Long employerId,
        String employerName,
        String title,
        String description,
        String category,
        int wage,
        String wageType,
        String district,
        String taluka,
        String village,
        BigDecimal latitude,
        BigDecimal longitude,
        LocalDate jobDate,
        int workersRequired,
        int acceptedCount,
        String status,
        LocalDateTime createdAt
) {
}
