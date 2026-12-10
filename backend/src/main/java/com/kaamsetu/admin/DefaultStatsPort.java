package com.kaamsetu.admin;

import org.springframework.stereotype.Component;

// Temporary stub returning zeros until Simran connects job and application counts.
@Component
public class DefaultStatsPort implements StatsPort {

    @Override
    public JobAndApplicationStats getJobAndApplicationStats() {
        return new JobAndApplicationStats(0L, 0L, 0L, 0L);
    }
}
