package com.kaamsetu.admin;

import com.kaamsetu.common.PageResponse;
import org.springframework.stereotype.Component;

import java.util.List;

// Temporary stub until Simran replaces it with a real report-module implementation.
@Component
public class DefaultAdminReportPort implements AdminReportPort {

    @Override
    public PageResponse<AdminReportResponse> listReports(String status, int page, int size) {
        return new PageResponse<>(List.of(), page, size, 0L, 0);
    }

    @Override
    public AdminReportResponse resolveReport(Long reportId) {
        return new AdminReportResponse(reportId, null, null, null, null, "RESOLVED", null);
    }
}
