package com.kaamsetu.admin;

import com.kaamsetu.common.PageResponse;

// Port for Simran's report module to implement admin report listing and resolution.
public interface AdminReportPort {

    PageResponse<AdminReportResponse> listReports(String status, int page, int size);

    AdminReportResponse resolveReport(Long reportId);
}
