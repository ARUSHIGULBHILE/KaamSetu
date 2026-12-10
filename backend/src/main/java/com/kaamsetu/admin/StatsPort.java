package com.kaamsetu.admin;

// Port for Simran's jobs and applications modules to supply non-test aggregate counts.
public interface StatsPort {

    JobAndApplicationStats getJobAndApplicationStats();

    record JobAndApplicationStats(
            long jobs,
            long applications,
            long acceptedApplications,
            long completedJobs
    ) {
    }
}
