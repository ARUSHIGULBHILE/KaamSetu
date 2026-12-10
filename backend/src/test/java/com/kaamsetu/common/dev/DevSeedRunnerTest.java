package com.kaamsetu.common.dev;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DevSeedRunnerTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(DevSeedRunner.class)
            .withBean(JdbcTemplate.class, () -> jdbcTemplate)
            .withBean(PasswordEncoder.class, () -> passwordEncoder);

    @Test
    void registersBeanOnlyWhenLocalProfileAndSeedTrueWithoutProd() {
        contextRunner
                .withPropertyValues("spring.profiles.active=local", "app.seed=true")
                .run(context -> assertThat(context).hasSingleBean(DevSeedRunner.class));

        contextRunner
                .withPropertyValues("spring.profiles.active=local", "app.seed=false")
                .run(context -> assertThat(context).doesNotHaveBean(DevSeedRunner.class));

        contextRunner
                .withPropertyValues("spring.profiles.active=prod", "app.seed=true")
                .run(context -> assertThat(context).doesNotHaveBean(DevSeedRunner.class));

        contextRunner
                .withPropertyValues("spring.profiles.active=local,prod", "app.seed=true")
                .run(context -> assertThat(context).doesNotHaveBean(DevSeedRunner.class));
    }

    @Test
    void refusesToRunUnderProdOrWithoutLocalAndSeedTrue() {
        MockEnvironment prodEnv = new MockEnvironment()
                .withProperty("app.seed", "true");
        prodEnv.setActiveProfiles("prod");
        new DevSeedRunner(jdbcTemplate, passwordEncoder, prodEnv).run(null);

        MockEnvironment localProdEnv = new MockEnvironment()
                .withProperty("app.seed", "true");
        localProdEnv.setActiveProfiles("local", "prod");
        new DevSeedRunner(jdbcTemplate, passwordEncoder, localProdEnv).run(null);

        MockEnvironment seedFalseEnv = new MockEnvironment()
                .withProperty("app.seed", "false");
        seedFalseEnv.setActiveProfiles("local");
        new DevSeedRunner(jdbcTemplate, passwordEncoder, seedFalseEnv).run(null);

        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    void seedsDataOnEmptyDatabaseAndSkipsWhenAlreadySeeded() throws Exception {
        MockEnvironment env = new MockEnvironment().withProperty("app.seed", "true");
        env.setActiveProfiles("local");
        DevSeedRunner runner = new DevSeedRunner(jdbcTemplate, passwordEncoder, env);

        // First run: all existence checks return 0.
        when(jdbcTemplate.queryForObject(anyString(), eq(Integer.class), any(Object[].class))).thenReturn(0);
        doAnswer(invocation -> {
            RowCallbackHandler handler = invocation.getArgument(1);
            String startPhone = invocation.getArgument(2);
            String endPhone = invocation.getArgument(3);
            long start = Long.parseLong(startPhone);
            long end = Long.parseLong(endPhone);
            ResultSet rs = mock(ResultSet.class);
            for (long phone = start; phone <= end; phone++) {
                when(rs.getString("phone")).thenReturn(Long.toString(phone));
                when(rs.getLong("id")).thenReturn(phone - 9000000000L);
                handler.processRow(rs);
            }
            return null;
        }).when(jdbcTemplate).query(anyString(), any(RowCallbackHandler.class), anyString(), anyString());

        when(jdbcTemplate.queryForList(anyString(), eq(Long.class), anyString(), anyString()))
                .thenReturn(List.of(101L, 102L, 103L, 104L, 105L));

        runner.run(null);

        // Verify invite codes (PILOT-TEST future + EXPIRED-TEST past).
        ArgumentCaptor<Timestamp> expiryCaptor = ArgumentCaptor.forClass(Timestamp.class);
        verify(jdbcTemplate).update(
                contains("INSERT INTO invite_codes"),
                eq("PILOT-TEST"),
                eq(100),
                expiryCaptor.capture()
        );
        assertThat(expiryCaptor.getValue().toLocalDateTime()).isAfter(LocalDateTime.now());

        ArgumentCaptor<Timestamp> expiredCaptor = ArgumentCaptor.forClass(Timestamp.class);
        verify(jdbcTemplate).update(
                contains("INSERT INTO invite_codes"),
                eq("EXPIRED-TEST"),
                eq(10),
                expiredCaptor.capture()
        );
        assertThat(expiredCaptor.getValue().toLocalDateTime()).isBefore(LocalDateTime.now());

        // Verify 15 users (10 workers + 5 employers).
        verify(jdbcTemplate, times(15)).update(
                contains("INSERT INTO users"),
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()
        );

        // Verify 20 jobs covering all 12 categories and future dates.
        ArgumentCaptor<String> categoryCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Date> jobDateCaptor = ArgumentCaptor.forClass(Date.class);
        verify(jdbcTemplate, times(20)).update(
                contains("INSERT INTO jobs"),
                any(), any(), any(), categoryCaptor.capture(), any(), any(), any(), any(), any(), jobDateCaptor.capture(), any(), any()
        );
        Set<String> seededCategories = new HashSet<>(categoryCaptor.getAllValues());
        assertThat(seededCategories).containsExactlyInAnyOrder(
                "FARMING", "SOWING", "HARVESTING", "IRRIGATION", "WEEDING", "PLOWING",
                "PLANTING", "SPRAYING", "LIVESTOCK", "PACKING", "TRANSPORT", "OTHER"
        );
        assertThat(jobDateCaptor.getAllValues())
                .allSatisfy(date -> assertThat(date.toLocalDate()).isAfter(LocalDate.now()));

        // Verify sample applications inserted in multiple statuses.
        ArgumentCaptor<String> appStatusCaptor = ArgumentCaptor.forClass(String.class);
        verify(jdbcTemplate, atLeastOnce()).update(
                contains("INSERT INTO applications"),
                any(), any(), appStatusCaptor.capture(), any()
        );
        assertThat(appStatusCaptor.getAllValues())
                .contains("PENDING", "ACCEPTED", "REJECTED", "WITHDRAWN");

        // Second run: all existence checks return > 0, so zero inserts occur.
        JdbcTemplate secondJdbc = mock(JdbcTemplate.class);
        when(secondJdbc.queryForObject(anyString(), eq(Integer.class), any(Object[].class))).thenReturn(1);
        new DevSeedRunner(secondJdbc, passwordEncoder, env).run(null);

        verify(secondJdbc, never()).update(anyString(), any(Object[].class));
    }
}
