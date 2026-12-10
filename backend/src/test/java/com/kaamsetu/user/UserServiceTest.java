package com.kaamsetu.user;

import com.kaamsetu.common.ApiException;
import com.kaamsetu.common.ErrorCode;
import com.kaamsetu.security.AuthPrincipal;
import com.kaamsetu.security.CurrentUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

// Unit tests for UserService profile retrieval, edits, and validation rules.
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, new CurrentUser(), new DefaultRatingProvider());
        AuthPrincipal principal = new AuthPrincipal(1L, Role.WORKER);
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of())
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void returnsCurrentUserProfileWithEmptySkillsWhenNull() {
        User user = buildWorker(1L);
        user.setSkills(null);
        given(userRepository.findById(1L)).willReturn(Optional.of(user));

        UserProfileResponse response = userService.getCurrentUserProfile();

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.phone()).isEqualTo("9876543210");
        assertThat(response.skills()).isEmpty();
    }

    @Test
    void updatesEditableFieldsAndRejectsInvalidSkillCategory() {
        User user = buildWorker(1L);
        given(userRepository.findById(1L)).willReturn(Optional.of(user));
        given(userRepository.save(any(User.class))).willAnswer(invocation -> invocation.getArgument(0));

        UpdateProfileRequest valid = new UpdateProfileRequest(
                "Ramesh Updated",
                "ramesh@example.com",
                "Satara",
                "Karad",
                "Umbraj",
                List.of("HARVESTING", "SOWING", "HARVESTING"),
                650,
                false,
                "en",
                new BigDecimal("17.285000"),
                new BigDecimal("74.181000")
        );

        UserProfileResponse updated = userService.updateCurrentUserProfile(valid);

        assertThat(updated.name()).isEqualTo("Ramesh Updated");
        assertThat(updated.email()).isEqualTo("ramesh@example.com");
        assertThat(updated.skills()).containsExactly("HARVESTING", "SOWING");
        assertThat(updated.isAvailable()).isFalse();
        assertThat(updated.preferredLanguage()).isEqualTo("en");
        assertThat(updated.role()).isEqualTo(Role.WORKER);
        assertThat(updated.phone()).isEqualTo("9876543210");

        UpdateProfileRequest invalidSkill = new UpdateProfileRequest(
                "Ramesh", null, "Pune", "Baramati", "Malegaon",
                List.of("INVALID_CAT"), 500, true, "mr", null, null
        );
        assertThatThrownBy(() -> userService.updateCurrentUserProfile(invalidSkill))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.VALIDATION_FAILED);
    }

    @Test
    void publicProfileThrowsNotFoundWhenMissing() {
        given(userRepository.findById(99L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getPublicProfile(99L))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.NOT_FOUND);
    }

    private User buildWorker(Long id) {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", id);
        user.setName("Ramesh Patil");
        user.setPhone("9876543210");
        user.setPasswordHash("$2a$10$hash");
        user.setRole(Role.WORKER);
        user.setDistrict("Pune");
        user.setTaluka("Baramati");
        user.setVillage("Malegaon");
        user.setAgeConfirmed(true);
        return user;
    }
}
