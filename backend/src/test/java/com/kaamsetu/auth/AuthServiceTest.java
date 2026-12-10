package com.kaamsetu.auth;

import com.kaamsetu.common.ApiException;
import com.kaamsetu.common.ErrorCode;
import com.kaamsetu.common.StatusResponse;
import com.kaamsetu.security.AuthPrincipal;
import com.kaamsetu.security.CurrentUser;
import com.kaamsetu.security.JwtService;
import com.kaamsetu.user.DefaultRatingProvider;
import com.kaamsetu.user.Role;
import com.kaamsetu.user.User;
import com.kaamsetu.user.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

// Unit tests for AuthService registration and login rules.
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private InviteCodeRepository inviteCodeRepository;

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        jwtService = new JwtService("kaamsetu-auth-unit-test-secret-32-bytes-long", 7);
        jwtService.init();
        authService = new AuthService(
                userRepository,
                inviteCodeRepository,
                passwordEncoder,
                jwtService,
                new DefaultRatingProvider(),
                new CurrentUser()
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void registersWorkerWithBcryptHashAndValidJwt() {
        RegisterRequest request = validRequest("WORKER", "9876543210", true, "v1.0", "PILOT-TEST");
        given(userRepository.existsByPhone("9876543210")).willReturn(false);
        given(inviteCodeRepository.tryConsume(eq("PILOT-TEST"), any())).willReturn(1);
        given(userRepository.save(any(User.class))).willAnswer(invocation -> {
            User u = invocation.getArgument(0);
            ReflectionTestUtils.setField(u, "id", 10L);
            return u;
        });

        AuthResponse response = authService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User saved = userCaptor.getValue();

        assertThat(passwordEncoder.matches("secret123", saved.getPasswordHash())).isTrue();
        assertThat(saved.getPasswordHash()).startsWith("$2");
        assertThat(saved.getConsentAcceptedAt()).isNotNull();
        assertThat(saved.getPreferredLanguage()).isEqualTo("mr");
        assertThat(jwtService.extractUserId(response.token())).isEqualTo(10L);
        assertThat(jwtService.extractRole(response.token())).isEqualTo(Role.WORKER);
        assertThat(response.user().role()).isEqualTo(Role.WORKER);
        assertThat(response.user().skills()).isEmpty();
    }

    @Test
    void rejectsDuplicatePhoneWithPhoneTaken() {
        RegisterRequest request = validRequest("EMPLOYER", "9876543210", true, "v1.0", "PILOT-TEST");
        given(userRepository.existsByPhone("9876543210")).willReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.PHONE_TAKEN);
    }

    @Test
    void rejectsAdminRoleAndUnconfirmedAgeAndMissingConsentAndBadInvite() {
        assertThatThrownBy(() -> authService.register(validRequest("ADMIN", "9876543210", true, "v1.0", "PILOT-TEST")))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.VALIDATION_FAILED);

        assertThatThrownBy(() -> authService.register(validRequest("WORKER", "9876543210", false, "v1.0", "PILOT-TEST")))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.VALIDATION_FAILED);

        assertThatThrownBy(() -> authService.register(validRequest("WORKER", "9876543210", true, "  ", "PILOT-TEST")))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.CONSENT_REQUIRED);

        RegisterRequest badInviteReq = validRequest("WORKER", "9876543210", true, "v1.0", "EXPIRED");
        given(userRepository.existsByPhone("9876543210")).willReturn(false);
        given(inviteCodeRepository.tryConsume(eq("EXPIRED"), any())).willReturn(0);

        assertThatThrownBy(() -> authService.register(badInviteReq))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INVITE);
    }

    @Test
    void loginRejectsWrongPasswordUnknownPhoneAndBlockedUser() {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", 5L);
        user.setPhone("9876543210");
        user.setName("Ramesh");
        user.setPasswordHash(passwordEncoder.encode("secret123"));
        user.setRole(Role.WORKER);
        user.setDistrict("Pune");
        user.setTaluka("Baramati");
        user.setVillage("Malegaon");
        user.setAgeConfirmed(true);

        given(userRepository.findByPhone("9999999999")).willReturn(Optional.empty());
        assertThatThrownBy(() -> authService.login(new LoginRequest("9999999999", "secret123")))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    assertThat(((ApiException) ex).getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
                    assertThat(ex.getMessage()).isEqualTo("Invalid phone or password");
                });

        given(userRepository.findByPhone("9876543210")).willReturn(Optional.of(user));
        assertThatThrownBy(() -> authService.login(new LoginRequest("9876543210", "wrongpass")))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    assertThat(((ApiException) ex).getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
                    assertThat(ex.getMessage()).isEqualTo("Invalid phone or password");
                });

        user.setBlocked(true);
        assertThatThrownBy(() -> authService.login(new LoginRequest("9876543210", "secret123")))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.USER_BLOCKED);

        user.setBlocked(false);
        user.setDeletedAt(java.time.LocalDateTime.now());
        assertThatThrownBy(() -> authService.login(new LoginRequest("9876543210", "secret123")))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    assertThat(((ApiException) ex).getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
                    assertThat(ex.getMessage()).isEqualTo("Invalid phone or password");
                });
    }

    @Test
    void registerTranslatesConcurrentDuplicatePhoneConstraintToPhoneTaken() {
        RegisterRequest req = validRequest("WORKER", "9876543210", true, "v1.0", "PILOT-TEST");
        given(userRepository.existsByPhone("9876543210")).willReturn(false);
        given(inviteCodeRepository.tryConsume(eq("PILOT-TEST"), any())).willReturn(1);
        given(userRepository.save(any(User.class)))
                .willThrow(new DataIntegrityViolationException("Duplicate entry '9876543210' for key 'users.uq_users_phone'"));

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.PHONE_TAKEN);
    }

    @Test
    void changePasswordUpdatesHashClearsFlagAndRejectsWrongOrSamePassword() {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", 5L);
        String originalHash = passwordEncoder.encode("tempPass123");
        user.setPasswordHash(originalHash);
        user.setRole(Role.WORKER);
        user.setMustChangePassword(true);

        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        new AuthPrincipal(5L, Role.WORKER), null, List.of()
                )
        );
        given(userRepository.findById(5L)).willReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.changePassword(new ChangePasswordRequest("wrongPass", "newSecret123")))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.UNAUTHORIZED);
        assertThat(user.getPasswordHash()).isEqualTo(originalHash);
        assertThat(user.isMustChangePassword()).isTrue();

        assertThatThrownBy(() -> authService.changePassword(new ChangePasswordRequest("tempPass123", "tempPass123")))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.VALIDATION_FAILED);

        given(userRepository.save(any(User.class))).willAnswer(invocation -> invocation.getArgument(0));
        StatusResponse response = authService.changePassword(new ChangePasswordRequest("tempPass123", "newSecret123"));

        assertThat(response.status()).isEqualTo("OK");
        assertThat(user.isMustChangePassword()).isFalse();
        assertThat(passwordEncoder.matches("newSecret123", user.getPasswordHash())).isTrue();
    }

    private RegisterRequest validRequest(
            String role,
            String phone,
            boolean ageConfirmed,
            String consentVersion,
            String inviteCode) {
        return new RegisterRequest(
                "Ramesh Patil",
                phone,
                "secret123",
                role,
                "Pune",
                "Baramati",
                "Malegaon",
                inviteCode,
                consentVersion,
                ageConfirmed,
                null
        );
    }
}
