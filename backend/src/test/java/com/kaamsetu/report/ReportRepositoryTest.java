package com.kaamsetu.report;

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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Repository slice test against MySQL (kaamsetu_test) with Flyway V1 and ddl-auto=validate.
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ImportAutoConfiguration(FlywayAutoConfiguration.class)
@ActiveProfiles("test")
class ReportRepositoryTest {

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void savesReportAsOpenAndFindsItByStatus() {
        User reporter = userRepository.saveAndFlush(TestFixtures.user("9000000401", Role.WORKER));

        Report saved = reportRepository.saveAndFlush(newReport(reporter.getId(), ReportTargetType.JOB, 1L));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getStatus()).isEqualTo(ReportStatus.OPEN);
        assertThat(reportRepository.findByStatus(ReportStatus.OPEN))
                .extracting(Report::getId)
                .contains(saved.getId());
        assertThat(reportRepository.findByStatus(ReportStatus.RESOLVED))
                .extracting(Report::getId)
                .doesNotContain(saved.getId());
    }

    @Test
    void resolvedReportMovesOutOfOpenList() {
        User reporter = userRepository.saveAndFlush(TestFixtures.user("9000000402", Role.WORKER));
        Report saved = reportRepository.saveAndFlush(newReport(reporter.getId(), ReportTargetType.USER, 2L));

        saved.setStatus(ReportStatus.RESOLVED);
        reportRepository.saveAndFlush(saved);

        assertThat(reportRepository.findByStatus(ReportStatus.OPEN))
                .extracting(Report::getId)
                .doesNotContain(saved.getId());
        assertThat(reportRepository.findByStatus(ReportStatus.RESOLVED))
                .extracting(Report::getId)
                .contains(saved.getId());
    }

    @Test
    void databaseRejectsReportFromUnknownReporter() {
        Report report = newReport(999999L, ReportTargetType.JOB, 1L);

        assertThatThrownBy(() -> reportRepository.saveAndFlush(report))
                .rootCause()
                .hasMessageContaining("foreign key constraint fails");
    }

    private Report newReport(Long reporterId, ReportTargetType targetType, Long targetId) {
        Report report = new Report();
        report.setReporterId(reporterId);
        report.setTargetType(targetType);
        report.setTargetId(targetId);
        report.setReason("Wrong information in the post");
        return report;
    }
}
