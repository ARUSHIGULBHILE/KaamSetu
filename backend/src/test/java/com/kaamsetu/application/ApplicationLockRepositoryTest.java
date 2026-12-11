package com.kaamsetu.application;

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
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

// Repository slice test for pessimistic locking and status counts against MySQL (kaamsetu_test).
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ImportAutoConfiguration(FlywayAutoConfiguration.class)
@ActiveProfiles("test")
class ApplicationLockRepositoryTest {

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void findByIdForUpdateReturnsJobAndCountsReturnAccurateNumbers() {
        User employer = userRepository.saveAndFlush(TestFixtures.user("9000000301", Role.EMPLOYER));
        User worker1 = userRepository.saveAndFlush(TestFixtures.user("9000000302", Role.WORKER));
        User worker2 = userRepository.saveAndFlush(TestFixtures.user("9000000303", Role.WORKER));
        User worker3 = userRepository.saveAndFlush(TestFixtures.user("9000000304", Role.WORKER));

        Job job = jobRepository.saveAndFlush(TestFixtures.job(employer.getId()));

        saveApplication(job.getId(), worker1.getId(), ApplicationStatus.ACCEPTED);
        saveApplication(job.getId(), worker2.getId(), ApplicationStatus.PENDING);
        saveApplication(job.getId(), worker3.getId(), ApplicationStatus.REJECTED);

        Job lockedJob = jobRepository.findByIdForUpdate(job.getId()).orElseThrow();

        assertThat(lockedJob.getId()).isEqualTo(job.getId());
        assertThat(applicationRepository.countByJobIdAndStatus(job.getId(), ApplicationStatus.ACCEPTED)).isEqualTo(1L);
        assertThat(applicationRepository.countByJobIdAndStatus(job.getId(), ApplicationStatus.PENDING)).isEqualTo(1L);
        assertThat(applicationRepository.countByJobIdAndStatus(job.getId(), ApplicationStatus.REJECTED)).isEqualTo(1L);
        assertThat(applicationRepository.countByJobIdAndStatus(job.getId(), ApplicationStatus.WITHDRAWN)).isZero();
    }

    private void saveApplication(Long jobId, Long workerId, ApplicationStatus status) {
        Application application = new Application();
        application.setJobId(jobId);
        application.setWorkerId(workerId);
        application.setStatus(status);
        applicationRepository.saveAndFlush(application);
    }
}
