package com.kaamsetu.review;

import com.kaamsetu.job.Job;
import com.kaamsetu.job.JobRepository;
import com.kaamsetu.support.TestFixtures;
import com.kaamsetu.user.Role;
import com.kaamsetu.user.User;
import com.kaamsetu.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Repository slice test against MySQL (kaamsetu_test) with Flyway V1 and ddl-auto=validate.
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ImportAutoConfiguration(FlywayAutoConfiguration.class)
@ActiveProfiles("test")
class ReviewRepositoryTest {

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void savesReviewAndFindsItByReviewedUser() {
        User employer = userRepository.saveAndFlush(TestFixtures.user("9000000301", Role.EMPLOYER));
        User worker = userRepository.saveAndFlush(TestFixtures.user("9000000302", Role.WORKER));
        Job job = jobRepository.saveAndFlush(TestFixtures.job(employer.getId()));

        Review saved = reviewRepository.saveAndFlush(newReview(job.getId(), employer.getId(), worker.getId(), 5));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getComment()).isNull();
        assertThat(reviewRepository.existsByJobIdAndReviewerIdAndReviewedUserId(
                job.getId(), employer.getId(), worker.getId())).isTrue();
        assertThat(reviewRepository.existsByJobIdAndReviewerIdAndReviewedUserId(
                job.getId(), worker.getId(), employer.getId())).isFalse();
        assertThat(reviewRepository.findByReviewedUserId(worker.getId())).hasSize(1);
    }

    @Test
    void rejectsSecondReviewForSameJobAndPair() {
        User employer = userRepository.saveAndFlush(TestFixtures.user("9000000303", Role.EMPLOYER));
        User worker = userRepository.saveAndFlush(TestFixtures.user("9000000304", Role.WORKER));
        Job job = jobRepository.saveAndFlush(TestFixtures.job(employer.getId()));
        reviewRepository.saveAndFlush(newReview(job.getId(), employer.getId(), worker.getId(), 4));

        Review duplicate = newReview(job.getId(), employer.getId(), worker.getId(), 5);

        assertThatThrownBy(() -> reviewRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void databaseRejectsRatingOutsideOneToFive() {
        User employer = userRepository.saveAndFlush(TestFixtures.user("9000000305", Role.EMPLOYER));
        User worker = userRepository.saveAndFlush(TestFixtures.user("9000000306", Role.WORKER));
        Job job = jobRepository.saveAndFlush(TestFixtures.job(employer.getId()));
        Review tooHigh = newReview(job.getId(), employer.getId(), worker.getId(), 6);

        assertThatThrownBy(() -> reviewRepository.saveAndFlush(tooHigh))
                .rootCause()
                .hasMessageContaining("chk_reviews_rating");
    }

    @Test
    void databaseRejectsReviewingYourself() {
        User employer = userRepository.saveAndFlush(TestFixtures.user("9000000307", Role.EMPLOYER));
        Job job = jobRepository.saveAndFlush(TestFixtures.job(employer.getId()));
        Review selfReview = newReview(job.getId(), employer.getId(), employer.getId(), 5);

        assertThatThrownBy(() -> reviewRepository.saveAndFlush(selfReview))
                .rootCause()
                .hasMessageContaining("chk_reviews_distinct_users");
    }

    private Review newReview(Long jobId, Long reviewerId, Long reviewedUserId, int rating) {
        Review review = new Review();
        review.setJobId(jobId);
        review.setReviewerId(reviewerId);
        review.setReviewedUserId(reviewedUserId);
        review.setRating(rating);
        return review;
    }
}
