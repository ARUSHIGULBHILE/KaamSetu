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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Repository slice test against MySQL (kaamsetu_test) with Flyway V1 and ddl-auto=validate.
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ImportAutoConfiguration(FlywayAutoConfiguration.class)
@ActiveProfiles("test")
class ApplicationRepositoryTest {

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void savesPendingApplicationAndCountsByStatus() {
        User employer = userRepository.saveAndFlush(TestFixtures.user("9000000201", Role.EMPLOYER));
        User worker = userRepository.saveAndFlush(TestFixtures.user("9000000202", Role.WORKER));
        Job job = jobRepository.saveAndFlush(TestFixtures.job(employer.getId()));

        Application saved = applicationRepository.saveAndFlush(newApplication(job.getId(), worker.getId()));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getAppliedAt()).isNotNull();
        assertThat(saved.getStatus()).isEqualTo(ApplicationStatus.PENDING);
        assertThat(applicationRepository.existsByJobIdAndWorkerId(job.getId(), worker.getId())).isTrue();
        assertThat(applicationRepository.existsByJobIdAndWorkerId(job.getId(), 999999L)).isFalse();
        assertThat(applicationRepository.countByJobIdAndStatus(job.getId(), ApplicationStatus.PENDING)).isEqualTo(1);
        assertThat(applicationRepository.countByJobIdAndStatus(job.getId(), ApplicationStatus.ACCEPTED)).isZero();
        assertThat(applicationRepository.findByJobId(job.getId())).hasSize(1);
        assertThat(applicationRepository.findByWorkerId(worker.getId())).hasSize(1);
        assertThat(applicationRepository.findByJobIdAndWorkerId(job.getId(), worker.getId())).isPresent();
    }

    @Test
    void rejectsApplyingTwiceToSameJob() {
        User employer = userRepository.saveAndFlush(TestFixtures.user("9000000203", Role.EMPLOYER));
        User worker = userRepository.saveAndFlush(TestFixtures.user("9000000204", Role.WORKER));
        Job job = jobRepository.saveAndFlush(TestFixtures.job(employer.getId()));
        applicationRepository.saveAndFlush(newApplication(job.getId(), worker.getId()));

        Application duplicate = newApplication(job.getId(), worker.getId());

        assertThatThrownBy(() -> applicationRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void sameWorkerCanApplyToDifferentJobs() {
        User employer = userRepository.saveAndFlush(TestFixtures.user("9000000205", Role.EMPLOYER));
        User worker = userRepository.saveAndFlush(TestFixtures.user("9000000206", Role.WORKER));
        Job firstJob = jobRepository.saveAndFlush(TestFixtures.job(employer.getId()));
        Job secondJob = jobRepository.saveAndFlush(TestFixtures.job(employer.getId()));

        applicationRepository.saveAndFlush(newApplication(firstJob.getId(), worker.getId()));
        applicationRepository.saveAndFlush(newApplication(secondJob.getId(), worker.getId()));

        assertThat(applicationRepository.findByWorkerId(worker.getId())).hasSize(2);
    }

    private Application newApplication(Long jobId, Long workerId) {
        Application application = new Application();
        application.setJobId(jobId);
        application.setWorkerId(workerId);
        return application;
    }
}
