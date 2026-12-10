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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

// Repository slice test for GET /api/jobs search specifications against MySQL (kaamsetu_test).
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ImportAutoConfiguration(FlywayAutoConfiguration.class)
@ActiveProfiles("test")
class JobSearchRepositoryTest {

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void returnsOnlyOpenAndNonPastJobs() {
        User employer = userRepository.saveAndFlush(TestFixtures.user("9000000201", Role.EMPLOYER));

        Job openToday = TestFixtures.job(employer.getId());
        openToday.setTitle("Open today");
        openToday.setJobDate(LocalDate.now());
        jobRepository.saveAndFlush(openToday);

        Job pastOpen = TestFixtures.job(employer.getId());
        pastOpen.setTitle("Past open");
        pastOpen.setJobDate(LocalDate.now().minusDays(1));
        jobRepository.saveAndFlush(pastOpen);

        Job assignedFuture = TestFixtures.job(employer.getId());
        assignedFuture.setTitle("Assigned future");
        assignedFuture.setStatus(JobStatus.ASSIGNED);
        jobRepository.saveAndFlush(assignedFuture);

        Job cancelledFuture = TestFixtures.job(employer.getId());
        cancelledFuture.setTitle("Cancelled future");
        cancelledFuture.setStatus(JobStatus.CANCELLED);
        jobRepository.saveAndFlush(cancelledFuture);

        Page<Job> results = jobRepository.findAll(
                JobSpecifications.openJobs(null, null, null, null, null, null),
                PageRequest.of(0, 20));

        assertThat(results.getContent())
                .extracting(Job::getTitle)
                .containsExactly("Open today");
    }

    @Test
    void filtersIndividuallyAndCombined() {
        User employer = userRepository.saveAndFlush(TestFixtures.user("9000000202", Role.EMPLOYER));
        LocalDate targetDate = LocalDate.now().plusDays(10);

        Job match = TestFixtures.job(employer.getId());
        match.setTitle("Organic sugarcane planting");
        match.setDescription("Morning shift at Baramati farm");
        match.setCategory(JobCategory.PLANTING);
        match.setDistrict("Pune");
        match.setTaluka("Baramati");
        match.setJobDate(targetDate);
        match.setWage(700);
        jobRepository.saveAndFlush(match);

        Job other = TestFixtures.job(employer.getId());
        other.setTitle("Irrigation helper");
        other.setDescription("Evening shift");
        other.setCategory(JobCategory.IRRIGATION);
        other.setDistrict("Nashik");
        other.setTaluka("Sinnar");
        other.setJobDate(LocalDate.now().plusDays(2));
        other.setWage(350);
        jobRepository.saveAndFlush(other);

        PageRequest page = PageRequest.of(0, 20);
        assertThat(jobRepository.findAll(JobSpecifications.openJobs(JobCategory.PLANTING, null, null, null, null, null), page))
                .extracting(Job::getTitle).containsExactly(match.getTitle());
        assertThat(jobRepository.findAll(JobSpecifications.openJobs(null, "pune", null, null, null, null), page))
                .extracting(Job::getTitle).containsExactly(match.getTitle());
        assertThat(jobRepository.findAll(JobSpecifications.openJobs(null, null, "baramati", null, null, null), page))
                .extracting(Job::getTitle).containsExactly(match.getTitle());
        assertThat(jobRepository.findAll(JobSpecifications.openJobs(null, null, null, targetDate, null, null), page))
                .extracting(Job::getTitle).containsExactly(match.getTitle());
        assertThat(jobRepository.findAll(JobSpecifications.openJobs(null, null, null, null, 600, null), page))
                .extracting(Job::getTitle).containsExactly(match.getTitle());
        assertThat(jobRepository.findAll(JobSpecifications.openJobs(null, null, null, null, null, "BARAMATI"), page))
                .extracting(Job::getTitle).containsExactly(match.getTitle());
        assertThat(jobRepository.findAll(
                JobSpecifications.openJobs(JobCategory.PLANTING, "Pune", "Baramati", targetDate, 650, "sugarcane"),
                page)).extracting(Job::getTitle).containsExactly(match.getTitle());
    }

    @Test
    void escapesPercentAndUnderscoreLiterallyInQuery() {
        User employer = userRepository.saveAndFlush(TestFixtures.user("9000000203", Role.EMPLOYER));

        Job literalPercent = TestFixtures.job(employer.getId());
        literalPercent.setTitle("50% extra bonus");
        literalPercent.setDescription("Regular work");
        jobRepository.saveAndFlush(literalPercent);

        Job plainNumber = TestFixtures.job(employer.getId());
        plainNumber.setTitle("500 extra bonus");
        plainNumber.setDescription("Regular work");
        jobRepository.saveAndFlush(plainNumber);

        Job literalUnderscore = TestFixtures.job(employer.getId());
        literalUnderscore.setTitle("Plot work");
        literalUnderscore.setDescription("row_1 section");
        jobRepository.saveAndFlush(literalUnderscore);

        Job plainChar = TestFixtures.job(employer.getId());
        plainChar.setTitle("Plot work");
        plainChar.setDescription("rowA1 section");
        jobRepository.saveAndFlush(plainChar);

        PageRequest page = PageRequest.of(0, 20);
        assertThat(jobRepository.findAll(JobSpecifications.openJobs(null, null, null, null, null, "50%"), page))
                .extracting(Job::getTitle)
                .containsExactly("50% extra bonus");
        assertThat(jobRepository.findAll(JobSpecifications.openJobs(null, null, null, null, null, "row_1"), page))
                .extracting(Job::getDescription)
                .containsExactly("row_1 section");
    }

    @Test
    void returnsPagedSliceAndTotals() {
        User employer = userRepository.saveAndFlush(TestFixtures.user("9000000204", Role.EMPLOYER));
        for (int i = 1; i <= 5; i++) {
            Job job = TestFixtures.job(employer.getId());
            job.setTitle("Job " + i);
            jobRepository.saveAndFlush(job);
        }

        PageRequest secondPage = PageRequest.of(1, 2, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<Job> results = jobRepository.findAll(
                JobSpecifications.openJobs(null, null, null, null, null, null),
                secondPage);

        assertThat(results.getContent()).hasSize(2);
        assertThat(results.getNumber()).isEqualTo(1);
        assertThat(results.getSize()).isEqualTo(2);
        assertThat(results.getTotalElements()).isEqualTo(5);
        assertThat(results.getTotalPages()).isEqualTo(3);
    }
}
