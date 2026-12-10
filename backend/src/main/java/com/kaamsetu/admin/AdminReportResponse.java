package com.kaamsetu.admin;

import java.time.LocalDateTime;

// Report shape returned on GET /api/admin/reports and PUT /api/admin/reports/{id}/resolve per docs/api-contract.md.
public record AdminReportResponse(
        Long id,
        Long reporterId,
        String targetType,
        Long targetId,
        String reason,
        String status,
        LocalDateTime createdAt
) {
}
