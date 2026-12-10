package com.kaamsetu.review;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// Database access for reviews.
public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByJobIdAndReviewerIdAndReviewedUserId(Long jobId, Long reviewerId, Long reviewedUserId);

    List<Review> findByReviewedUserId(Long reviewedUserId);
}
