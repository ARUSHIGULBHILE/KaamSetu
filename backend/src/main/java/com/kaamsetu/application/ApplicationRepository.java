package com.kaamsetu.application;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

// Database access for job applications.
public interface ApplicationRepository extends JpaRepository<Application, Long> {

    boolean existsByJobIdAndWorkerId(Long jobId, Long workerId);

    Optional<Application> findByJobIdAndWorkerId(Long jobId, Long workerId);

    long countByJobIdAndStatus(Long jobId, ApplicationStatus status);

    List<Application> findByJobId(Long jobId);

    List<Application> findByWorkerId(Long workerId);
}
