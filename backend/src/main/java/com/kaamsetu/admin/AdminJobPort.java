package com.kaamsetu.admin;

import com.kaamsetu.common.PageResponse;

// Port for Simran's job module to implement admin job listing and removal.
public interface AdminJobPort {

    PageResponse<AdminJobResponse> listJobs(String status, int page, int size);

    AdminJobResponse removeJob(Long jobId);
}
