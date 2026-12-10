package com.kaamsetu.admin;

import com.kaamsetu.common.ApiException;
import com.kaamsetu.common.ErrorCode;
import com.kaamsetu.common.PageResponse;
import com.kaamsetu.security.CurrentUser;
import com.kaamsetu.user.RatingProvider;
import com.kaamsetu.user.Role;
import com.kaamsetu.user.User;
import com.kaamsetu.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Set;

// Handles admin moderation, password resets, and platform stats per docs/api-contract.md.
@Service
public class AdminService {

    private static final int TEMP_PASSWORD_LENGTH = 12;
    private static final int MAX_PAGE_SIZE = 100;
    private static final String TEMP_PASSWORD_CHARS =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Set<String> ALLOWED_JOB_STATUSES =
            Set.of("OPEN", "ASSIGNED", "COMPLETED", "CANCELLED");
    private static final Set<String> ALLOWED_REPORT_STATUSES =
            Set.of("OPEN", "RESOLVED");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUser currentUser;
    private final RatingProvider ratingProvider;
    private final AdminJobPort adminJobPort;
    private final AdminReportPort adminReportPort;
    private final StatsPort statsPort;

    public AdminService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            CurrentUser currentUser,
            RatingProvider ratingProvider,
            AdminJobPort adminJobPort,
            AdminReportPort adminReportPort,
            StatsPort statsPort) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentUser = currentUser;
        this.ratingProvider = ratingProvider;
        this.adminJobPort = adminJobPort;
        this.adminReportPort = adminReportPort;
        this.statsPort = statsPort;
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminUserResponse> listUsers(
            String rawRole,
            Boolean blocked,
            String rawQuery,
            int page,
            int size) {
        validatePagination(page, size);
        Role role = parseOptionalRole(rawRole);
        String query = normalizeBlank(rawQuery);

        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
        Page<AdminUserResponse> result = userRepository.searchAdminUsers(role, blocked, query, pageable)
                .map(this::toAdminUserResponse);
        return PageResponse.from(result);
    }

    @Transactional
    public AdminUserResponse blockUser(Long userId) {
        if (userId.equals(currentUser.id())) {
            throw new ApiException(ErrorCode.FORBIDDEN, "Cannot block your own account");
        }
        User user = loadUser(userId);
        if (user.getRole() == Role.ADMIN) {
            throw new ApiException(ErrorCode.FORBIDDEN, "Cannot block an admin account");
        }
        user.setBlocked(true);
        return toAdminUserResponse(userRepository.save(user));
    }

    @Transactional
    public AdminUserResponse unblockUser(Long userId) {
        User user = loadUser(userId);
        user.setBlocked(false);
        return toAdminUserResponse(userRepository.save(user));
    }

    @Transactional
    public ResetPasswordResponse resetPassword(Long userId) {
        User user = loadUser(userId);
        if (user.getRole() == Role.ADMIN) {
            throw new ApiException(ErrorCode.FORBIDDEN, "Cannot reset an admin account password");
        }
        String temporaryPassword = generateTemporaryPassword();
        user.setPasswordHash(passwordEncoder.encode(temporaryPassword));
        user.setMustChangePassword(true);
        userRepository.save(user);
        // Return temporary password once; never log it.
        return new ResetPasswordResponse(temporaryPassword);
    }

    public PageResponse<AdminJobResponse> listJobs(String rawStatus, int page, int size) {
        validatePagination(page, size);
        String status = validateOptionalFilter(rawStatus, ALLOWED_JOB_STATUSES, "job status");
        return adminJobPort.listJobs(status, page, size);
    }

    public AdminJobResponse removeJob(Long jobId) {
        return adminJobPort.removeJob(jobId);
    }

    public PageResponse<AdminReportResponse> listReports(String rawStatus, int page, int size) {
        validatePagination(page, size);
        String status = validateOptionalFilter(rawStatus, ALLOWED_REPORT_STATUSES, "report status");
        return adminReportPort.listReports(status, page, size);
    }

    public AdminReportResponse resolveReport(Long reportId) {
        return adminReportPort.resolveReport(reportId);
    }

    @Transactional(readOnly = true)
    public AdminStatsResponse getStats() {
        long workers = userRepository.countByRoleAndIsTestFalseAndDeletedAtIsNull(Role.WORKER);
        long employers = userRepository.countByRoleAndIsTestFalseAndDeletedAtIsNull(Role.EMPLOYER);
        StatsPort.JobAndApplicationStats jobStats = statsPort.getJobAndApplicationStats();
        return new AdminStatsResponse(
                workers,
                employers,
                jobStats.jobs(),
                jobStats.applications(),
                jobStats.acceptedApplications(),
                jobStats.completedJobs()
        );
    }

    private User loadUser(Long userId) {
        return userRepository.findById(userId)
                .filter(user -> user.getDeletedAt() == null)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "User not found"));
    }

    private AdminUserResponse toAdminUserResponse(User user) {
        return AdminUserResponse.from(user, ratingProvider.getRatingForUser(user.getId()));
    }

    private void validatePagination(int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new ApiException(
                    ErrorCode.VALIDATION_FAILED,
                    "page must be >= 0 and size must be between 1 and " + MAX_PAGE_SIZE
            );
        }
    }

    private Role parseOptionalRole(String rawRole) {
        String normalized = normalizeBlank(rawRole);
        if (normalized == null) {
            return null;
        }
        try {
            return Role.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "Invalid role filter: " + normalized);
        }
    }

    private String validateOptionalFilter(String rawValue, Set<String> allowedValues, String label) {
        String normalized = normalizeBlank(rawValue);
        if (normalized == null) {
            return null;
        }
        if (!allowedValues.contains(normalized)) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "Invalid " + label + ": " + normalized);
        }
        return normalized;
    }

    private String normalizeBlank(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String generateTemporaryPassword() {
        StringBuilder sb = new StringBuilder(TEMP_PASSWORD_LENGTH);
        for (int i = 0; i < TEMP_PASSWORD_LENGTH; i++) {
            sb.append(TEMP_PASSWORD_CHARS.charAt(SECURE_RANDOM.nextInt(TEMP_PASSWORD_CHARS.length())));
        }
        return sb.toString();
    }
}
