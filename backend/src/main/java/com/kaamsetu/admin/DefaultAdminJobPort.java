package com.kaamsetu.admin;

import com.kaamsetu.common.PageResponse;
import org.springframework.stereotype.Component;

import java.util.List;

// Temporary stub until Simran replaces it with a real job-module implementation.
@Component
public class DefaultAdminJobPort implements AdminJobPort {

    @Override
    public PageResponse<AdminJobResponse> listJobs(String status, int page, int size) {
        return new PageResponse<>(List.of(), page, size, 0L, 0);
    }

    @Override
    public AdminJobResponse removeJob(Long jobId) {
        return new AdminJobResponse(
                jobId, null, null, null, null, null, 0, null,
                null, null, null, null, null, null, 0, 0, "CANCELLED", null
        );
    }
}
