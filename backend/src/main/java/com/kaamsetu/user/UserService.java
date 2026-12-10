package com.kaamsetu.user;

import com.kaamsetu.common.ApiException;
import com.kaamsetu.common.ErrorCode;
import com.kaamsetu.common.StatusResponse;
import com.kaamsetu.job.JobCategory;
import com.kaamsetu.security.CurrentUser;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

// Handles profile retrieval, updates, and account anonymisation per docs/api-contract.md.
@Service
public class UserService {

    private final UserRepository userRepository;
    private final CurrentUser currentUser;
    private final RatingProvider ratingProvider;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            CurrentUser currentUser,
            RatingProvider ratingProvider,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.currentUser = currentUser;
        this.ratingProvider = ratingProvider;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getCurrentUserProfile() {
        User user = loadUser(currentUser.id());
        return UserProfileResponse.from(user, ratingProvider.getRatingForUser(user.getId()));
    }

    @Transactional
    public UserProfileResponse updateCurrentUserProfile(UpdateProfileRequest request) {
        User user = loadUser(currentUser.id());

        user.setName(request.name().trim());
        user.setEmail(request.email() == null || request.email().isBlank() ? null : request.email().trim());
        user.setDistrict(request.district().trim());
        user.setTaluka(request.taluka().trim());
        user.setVillage(request.village().trim());
        user.setSkills(validateAndFormatSkills(request.skills()));
        user.setExpectedWage(request.expectedWage());
        if (request.isAvailable() != null) {
            user.setAvailable(request.isAvailable());
        }
        if (request.preferredLanguage() != null) {
            user.setPreferredLanguage(request.preferredLanguage());
        }
        user.setLatitude(request.latitude());
        user.setLongitude(request.longitude());

        User saved = userRepository.save(user);
        return UserProfileResponse.from(saved, ratingProvider.getRatingForUser(saved.getId()));
    }

    @Transactional
    public StatusResponse deleteCurrentUserAccount() {
        User user = loadUser(currentUser.id());

        // Anonymise PII instead of hard-deleting so jobs, applications, and reviews remain intact.
        user.setName("Deleted User");
        user.setPhone("del_" + user.getId());
        user.setEmail(null);
        // village is NOT NULL in V1__init.sql, so clear it with an empty string.
        user.setVillage("");
        user.setSkills(null);
        user.setExpectedWage(null);
        user.setLatitude(null);
        user.setLongitude(null);
        user.setAvailable(false);
        user.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
        user.setDeletedAt(LocalDateTime.now());
        user.setBlocked(true);

        userRepository.save(user);
        return StatusResponse.ok();
    }

    @Transactional(readOnly = true)
    public PublicUserResponse getPublicProfile(Long userId) {
        User user = loadUser(userId);
        if (user.getDeletedAt() != null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "User not found");
        }
        return PublicUserResponse.from(user, ratingProvider.getRatingForUser(user.getId()));
    }

    private User loadUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "User not found"));
    }

    private String validateAndFormatSkills(List<String> skills) {
        if (skills == null || skills.isEmpty()) {
            return null;
        }
        Set<String> valid = new LinkedHashSet<>();
        for (String skill : skills) {
            if (skill == null || skill.isBlank()) {
                throw new ApiException(ErrorCode.VALIDATION_FAILED, "Invalid skill category: " + skill);
            }
            try {
                valid.add(JobCategory.valueOf(skill).name());
            } catch (IllegalArgumentException ex) {
                throw new ApiException(ErrorCode.VALIDATION_FAILED, "Invalid skill category: " + skill);
            }
        }
        return String.join(",", valid);
    }
}
