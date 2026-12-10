package com.kaamsetu.auth;

import com.kaamsetu.common.ApiException;
import com.kaamsetu.common.ErrorCode;
import com.kaamsetu.common.StatusResponse;
import com.kaamsetu.security.CurrentUser;
import com.kaamsetu.security.JwtService;
import com.kaamsetu.user.RatingProvider;
import com.kaamsetu.user.Role;
import com.kaamsetu.user.User;
import com.kaamsetu.user.UserProfileResponse;
import com.kaamsetu.user.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

// Handles user registration and login per docs/api-contract.md.
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final InviteCodeRepository inviteCodeRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RatingProvider ratingProvider;
    private final CurrentUser currentUser;

    public AuthService(
            UserRepository userRepository,
            InviteCodeRepository inviteCodeRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RatingProvider ratingProvider,
            CurrentUser currentUser) {
        this.userRepository = userRepository;
        this.inviteCodeRepository = inviteCodeRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.ratingProvider = ratingProvider;
        this.currentUser = currentUser;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        Role role = parsePublicRole(request.role());

        if (request.consentVersion() == null || request.consentVersion().isBlank()) {
            throw new ApiException(ErrorCode.CONSENT_REQUIRED, "Consent version is required");
        }
        if (!Boolean.TRUE.equals(request.ageConfirmed())) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "You must confirm that you are 18 or older");
        }
        if (request.inviteCode() == null || request.inviteCode().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_INVITE, "Invite code is required");
        }

        String phone = request.phone().trim();
        if (userRepository.existsByPhone(phone)) {
            throw new ApiException(ErrorCode.PHONE_TAKEN, "Phone number is already registered");
        }

        LocalDateTime now = LocalDateTime.now();
        int updated = inviteCodeRepository.tryConsume(request.inviteCode().trim(), now);
        if (updated == 0) {
            throw new ApiException(ErrorCode.INVALID_INVITE, "Invite code is invalid, expired, or fully used");
        }

        User user = new User();
        user.setName(request.name().trim());
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(role);
        user.setDistrict(request.district().trim());
        user.setTaluka(request.taluka().trim());
        user.setVillage(request.village().trim());
        user.setPreferredLanguage(
                request.preferredLanguage() == null || request.preferredLanguage().isBlank()
                        ? "mr"
                        : request.preferredLanguage()
        );
        user.setAgeConfirmed(true);
        user.setConsentVersion(request.consentVersion().trim());
        user.setConsentAcceptedAt(now);

        User saved;
        try {
            saved = userRepository.save(user);
        } catch (DataIntegrityViolationException ex) {
            // Handle concurrent duplicate-phone race safely at the DB unique constraint boundary.
            throw new ApiException(ErrorCode.PHONE_TAKEN, "Phone number is already registered");
        }
        String token = jwtService.generateToken(saved.getId(), saved.getRole());
        RatingProvider.RatingSummary rating = new RatingProvider.RatingSummary(0.0, 0L);
        return new AuthResponse(token, UserProfileResponse.from(saved, rating));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByPhone(request.phone().trim())
                .orElseThrow(() -> new ApiException(ErrorCode.UNAUTHORIZED, "Invalid phone or password"));

        if (user.getDeletedAt() != null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(ErrorCode.UNAUTHORIZED, "Invalid phone or password");
        }
        if (user.isBlocked()) {
            throw new ApiException(ErrorCode.USER_BLOCKED, "Account is blocked");
        }

        String token = jwtService.generateToken(user.getId(), user.getRole());
        RatingProvider.RatingSummary rating = ratingProvider.getRatingForUser(user.getId());
        return new AuthResponse(token, UserProfileResponse.from(user, rating));
    }

    @Transactional
    public StatusResponse changePassword(ChangePasswordRequest request) {
        User user = userRepository.findById(currentUser.id())
                .orElseThrow(() -> new ApiException(ErrorCode.UNAUTHORIZED, "Authentication required"));

        if (!passwordEncoder.matches(request.oldPassword(), user.getPasswordHash())) {
            throw new ApiException(ErrorCode.UNAUTHORIZED, "Current password is incorrect");
        }
        if (request.newPassword().equals(request.oldPassword())) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "New password must be different from current password");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setMustChangePassword(false);
        userRepository.save(user);
        return StatusResponse.ok();
    }

    private Role parsePublicRole(String rawRole) {
        if ("WORKER".equals(rawRole)) {
            return Role.WORKER;
        }
        if ("EMPLOYER".equals(rawRole)) {
            return Role.EMPLOYER;
        }
        // Admin or any unknown role is rejected with VALIDATION_FAILED per docs/api-contract.md.
        throw new ApiException(ErrorCode.VALIDATION_FAILED, "Role must be WORKER or EMPLOYER");
    }
}
