package com.kaamsetu.user;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Repository slice test against MySQL (kaamsetu_test) with Flyway V1 and ddl-auto=validate.
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ImportAutoConfiguration(FlywayAutoConfiguration.class)
@ActiveProfiles("test")
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void savesAndFindsUserByPhone() {
        User user = buildUser("9876543210");

        User saved = userRepository.saveAndFlush(user);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(userRepository.existsByPhone("9876543210")).isTrue();
        assertThat(userRepository.existsByPhone("9999999999")).isFalse();

        User found = userRepository.findByPhone("9876543210").orElseThrow();
        assertThat(found.getName()).isEqualTo("Ramesh Patil");
        assertThat(found.getRole()).isEqualTo(Role.WORKER);
        assertThat(found.getPreferredLanguage()).isEqualTo("mr");
        assertThat(found.isAvailable()).isTrue();
        assertThat(found.getLatitude()).isEqualByComparingTo("18.151200");
    }

    @Test
    void rejectsDuplicatePhone() {
        userRepository.saveAndFlush(buildUser("9876543211"));

        User duplicate = buildUser("9876543211");
        assertThatThrownBy(() -> userRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private User buildUser(String phone) {
        User user = new User();
        user.setName("Ramesh Patil");
        user.setPhone(phone);
        user.setPasswordHash("hashed-password");
        user.setRole(Role.WORKER);
        user.setDistrict("Pune");
        user.setTaluka("Baramati");
        user.setVillage("Malegaon");
        user.setLatitude(new BigDecimal("18.151200"));
        user.setLongitude(new BigDecimal("74.576700"));
        user.setSkills("HARVESTING");
        user.setExpectedWage(500);
        user.setAgeConfirmed(true);
        user.setConsentAcceptedAt(LocalDateTime.now());
        user.setConsentVersion("v1.0");
        return user;
    }
}
