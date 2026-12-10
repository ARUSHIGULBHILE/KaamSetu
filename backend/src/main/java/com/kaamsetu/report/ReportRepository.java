package com.kaamsetu.report;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// Database access for reports.
public interface ReportRepository extends JpaRepository<Report, Long> {

    List<Report> findByStatus(ReportStatus status);
}
