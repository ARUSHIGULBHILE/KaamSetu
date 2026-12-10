package com.kaamsetu.job;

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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Repository slice test against MySQL (kaamsetu_test) with Flyway V1 and ddl-auto=validate.
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ImportAutoConfiguration(FlywayAutoConfiguration.class)
@ActiveProfiles("test")
class JobRepositoryTest {

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void savesJobWithDefaultsAndFindsByEmployer() {
        User employer = userRepository.saveAndFlush(TestFixtures.user("9000000101", Role.EMPLOYER));

        Job saved = jobRepository.saveAndFlush(TestFixtures.job(employer.getId()));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getStatus()).isEqualTo(JobStatus.OPEN);

        Page<Job> page = jobRepository.findByEmployerId(employer.getId(), PageRequest.of(0, 10));
        assertThat(page.getTotalElements()).isEqualTo(1);
        Job found = page.getContent().get(0);
        assertThat(found.getCategory()).isEqualTo(JobCategory.HARVESTING);
        assertThat(found.getWageType()).isEqualTo(WageType.PER_DAY);
        assertThat(found.getWorkersRequired()).isEqualTo(3);
    }

    @Test
    void doesNotReturnJobsOfOtherEmployers() {
        User employerA = userRepository.saveAndFlush(TestFixtures.user("9000000102", Role.EMPLOYER));
        User employerB = userRepository.saveAndFlush(TestFixtures.user("9000000103", Role.EMPLOYER));
        jobRepository.saveAndFlush(TestFixtures.job(employerA.getId()));

        Page<Job> page = jobRepository.findByEmployerId(employerB.getId(), PageRequest.of(0, 10));

        assertThat(page.getTotalElements()).isZero();
    }

    @Test
    void databaseRejectsZeroWage() {
        User employer = userRepository.saveAndFlush(TestFixtures.user("9000000104", Role.EMPLOYER));
        Job job = TestFixtures.job(employer.getId());
        job.setWage(0);

        assertThatThrownBy(() -> jobRepository.saveAndFlush(job))
                .rootCause()
                .hasMessageContaining("chk_jobs_wage");
    }

    @Test
    void databaseRejectsJobForUnknownEmployer() {
        Job job = TestFixtures.job(999999L);

        assertThatThrownBy(() -> jobRepository.saveAndFlush(job))
                .rootCause()
                .hasMessageContaining("foreign key constraint fails");
    }
}
