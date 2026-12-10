package com.kaamsetu.admin;

// Non-test aggregate counts returned by GET /api/admin/stats.
public record AdminStatsResponse(
        long workers,
        long employers,
        long jobs,
        long applications,
        long acceptedApplications,
        long completedJobs
) {
}
