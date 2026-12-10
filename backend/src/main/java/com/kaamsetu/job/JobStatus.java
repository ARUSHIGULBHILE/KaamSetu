package com.kaamsetu.job;

// Job lifecycle. Matches chk_jobs_status in V1__init.sql.
public enum JobStatus {
    OPEN,
    ASSIGNED,
    COMPLETED,
    CANCELLED
}
