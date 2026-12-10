package com.kaamsetu.admin;

import com.kaamsetu.common.ApiException;
import com.kaamsetu.common.ErrorCode;
import com.kaamsetu.common.PageResponse;
import com.kaamsetu.security.AuthPrincipal;
import com.kaamsetu.security.CurrentUser;
import com.kaamsetu.user.DefaultRatingProvider;
import com.kaamsetu.user.Role;
import com.kaamsetu.user.User;
import com.kaamsetu.user.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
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
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private UserRepository userRepository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private AdminService adminService;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        new AuthPrincipal(1L, Role.ADMIN), null, List.of()
                )
        );
        adminService = new AdminService(
                userRepository,
                passwordEncoder,
                new CurrentUser(),
                new DefaultRatingProvider(),
                new DefaultAdminJobPort(),
                new DefaultAdminReportPort(),
                new DefaultStatsPort()
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void listUsersAppliesFiltersAndMapsPageResponse() {
        User worker = user(5L, Role.WORKER, false);
        when(userRepository.searchAdminUsers(eq(Role.WORKER), eq(false), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(worker), PageRequest.of(0, 20), 1));

        PageResponse<AdminUserResponse> result = adminService.listUsers("WORKER", false, "   ", 0, 20);

        assertThat(result.number()).isZero();
        assertThat(result.size()).isEqualTo(20);
        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(result.totalPages()).isEqualTo(1);
        assertThat(result.content()).hasSize(1);
        assertThat(result.content().get(0).id()).isEqualTo(5L);
        assertThat(result.content().get(0).isBlocked()).isFalse();
    }

    @Test
    void blockAndUnblockEnforceSelfAdminAndNotFoundChecks() {
        User worker = user(5L, Role.WORKER, false);
        User otherAdmin = user(2L, Role.ADMIN, false);

        when(userRepository.findById(5L)).thenReturn(Optional.of(worker));
        when(userRepository.findById(2L)).thenReturn(Optional.of(otherAdmin));
        when(userRepository.findById(99L)).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        AdminUserResponse blocked = adminService.blockUser(5L);
        assertThat(blocked.isBlocked()).isTrue();

        AdminUserResponse unblocked = adminService.unblockUser(5L);
        assertThat(unblocked.isBlocked()).isFalse();

        assertThatThrownBy(() -> adminService.blockUser(1L))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FORBIDDEN);

        assertThatThrownBy(() -> adminService.blockUser(2L))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FORBIDDEN);

        assertThatThrownBy(() -> adminService.blockUser(99L))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.NOT_FOUND);
    }

    @Test
    void resetPasswordGeneratesNewHashSetsMustChangeAndRejectsAdmin() {
        User worker = user(5L, Role.WORKER, false);
        String oldHash = worker.getPasswordHash();
        User otherAdmin = user(2L, Role.ADMIN, false);

        when(userRepository.findById(5L)).thenReturn(Optional.of(worker));
        when(userRepository.findById(2L)).thenReturn(Optional.of(otherAdmin));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        ResetPasswordResponse response = adminService.resetPassword(5L);

        assertThat(response.temporaryPassword()).hasSize(12);
        assertThat(worker.getPasswordHash()).isNotEqualTo(oldHash);
        assertThat(passwordEncoder.matches(response.temporaryPassword(), worker.getPasswordHash())).isTrue();
        assertThat(worker.isMustChangePassword()).isTrue();
        verify(userRepository).save(worker);

        assertThatThrownBy(() -> adminService.resetPassword(2L))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FORBIDDEN);
    }

    @Test
    void getStatsCombinesRealNonTestUserCountsWithStatsPort() {
        when(userRepository.countByRoleAndIsTestFalseAndDeletedAtIsNull(Role.WORKER)).thenReturn(14L);
        when(userRepository.countByRoleAndIsTestFalseAndDeletedAtIsNull(Role.EMPLOYER)).thenReturn(6L);

        AdminStatsResponse stats = adminService.getStats();

        assertThat(stats.workers()).isEqualTo(14L);
        assertThat(stats.employers()).isEqualTo(6L);
        assertThat(stats.jobs()).isZero();
        assertThat(stats.applications()).isZero();
        assertThat(stats.acceptedApplications()).isZero();
        assertThat(stats.completedJobs()).isZero();
    }

    @Test
    void invalidFiltersAndPaginationThrowValidationFailed() {
        assertThatThrownBy(() -> adminService.listUsers("BOGUS", null, null, 0, 20))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.VALIDATION_FAILED);

        assertThatThrownBy(() -> adminService.listJobs("BOGUS", 0, 20))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.VALIDATION_FAILED);

        assertThatThrownBy(() -> adminService.listReports("BOGUS", 0, 20))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.VALIDATION_FAILED);

        assertThatThrownBy(() -> adminService.listUsers(null, null, null, -1, 20))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.VALIDATION_FAILED);
    }

    private User user(Long id, Role role, boolean blocked) {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", id);
        user.setName("Test User");
        user.setPhone("980000000" + id);
        user.setPasswordHash(passwordEncoder.encode("OldPass@123"));
        user.setRole(role);
        user.setDistrict("Pune");
        user.setTaluka("Baramati");
        user.setVillage("Malegaon");
        user.setBlocked(blocked);
        user.setAgeConfirmed(true);
        return user;
    }
}
