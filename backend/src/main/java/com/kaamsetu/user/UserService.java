package com.kaamsetu.user;

import com.kaamsetu.common.ApiException;
import com.kaamsetu.common.ErrorCode;
import com.kaamsetu.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

// Handles profile retrieval and updates per docs/api-contract.md.
@Service
public class UserService {

    // Must stay aligned with V1__init.sql jobs.category CHECK constraint.
    private static final Set<String> ALLOWED_SKILL_CATEGORIES = Set.of(
            "FARMING", "SOWING", "HARVESTING", "IRRIGATION", "WEEDING", "PLOWING",
            "PLANTING", "SPRAYING", "LIVESTOCK", "PACKING", "TRANSPORT", "OTHER"
    );

    private final UserRepository userRepository;
    private final CurrentUser currentUser;
    private final RatingProvider ratingProvider;

    public UserService(
            UserRepository userRepository,
            CurrentUser currentUser,
            RatingProvider ratingProvider) {
        this.userRepository = userRepository;
        this.currentUser = currentUser;
        this.ratingProvider = ratingProvider;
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

    @Transactional(readOnly = true)
    public PublicUserResponse getPublicProfile(Long userId) {
        User user = loadUser(userId);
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
            if (skill == null || skill.isBlank() || !ALLOWED_SKILL_CATEGORIES.contains(skill)) {
                throw new ApiException(ErrorCode.VALIDATION_FAILED, "Invalid skill category: " + skill);
            }
            valid.add(skill);
        }
        return String.join(",", valid);
    }
}
