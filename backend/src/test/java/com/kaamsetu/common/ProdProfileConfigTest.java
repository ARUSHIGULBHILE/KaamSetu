package com.kaamsetu.common;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

// Verifies application.yml + application-prod.yml property resolution with the prod profile.
class ProdProfileConfigTest {

    @Test
    void prodProfileForcesSeedFalseValidateDdlAndHidesErrors() {
        StandardEnvironment env = new StandardEnvironment();
        env.setActiveProfiles("prod");
        env.getPropertySources().addFirst(new MapPropertySource("testEnvVars", Map.of(
                "PORT", "9090",
                "DB_URL", "jdbc:mysql://mysql:3306/kaamsetu",
                "DB_USER", "kaamsetu_app",
                "DB_PASSWORD", "test-db-password",
                "JWT_SECRET", "prod-test-jwt-secret-key-at-least-32-bytes",
                "ADMIN_PHONE", "9999999999",
                "ADMIN_PASSWORD", "test-admin-password",
                // Even if APP_SEED=true is present in the environment, application-prod.yml forces app.seed=false.
                "APP_SEED", "true"
        )));

        ConfigDataEnvironmentPostProcessor.applyTo(env);

        assertThat(env.getProperty("app.seed")).isEqualTo("false");
        assertThat(env.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
        assertThat(env.getProperty("spring.flyway.enabled")).isEqualTo("true");
        assertThat(env.getProperty("server.error.include-stacktrace")).isEqualTo("never");
        assertThat(env.getProperty("server.error.include-message")).isEqualTo("never");
        assertThat(env.getProperty("server.error.include-binding-errors")).isEqualTo("never");
        assertThat(env.getProperty("server.port")).isEqualTo("9090");
        assertThat(env.getProperty("spring.datasource.url")).isEqualTo("jdbc:mysql://mysql:3306/kaamsetu");
        assertThat(env.getProperty("app.jwt.secret")).isEqualTo("prod-test-jwt-secret-key-at-least-32-bytes");
        assertThat(env.getProperty("app.admin.phone")).isEqualTo("9999999999");
    }
}
