package com.kaamsetu.admin;

import com.kaamsetu.user.RatingProvider;
import com.kaamsetu.user.Role;
import com.kaamsetu.user.User;
import com.kaamsetu.user.UserProfileResponse;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

// Admin view of a user account including moderation and test flags, never exposing passwordHash.
public record AdminUserResponse(
        Long id,
        String name,
        String phone,
        String email,
        Role role,
        String district,
        String taluka,
        String village,
        BigDecimal latitude,
        BigDecimal longitude,
        List<String> skills,
        Integer expectedWage,
        boolean isAvailable,
        String preferredLanguage,
        boolean mustChangePassword,
        boolean isBlocked,
        boolean isTest,
        LocalDateTime createdAt,
        double ratingAvg,
        long ratingCount
) {

    public static AdminUserResponse from(User user, RatingProvider.RatingSummary rating) {
        return new AdminUserResponse(
                user.getId(),
                user.getName(),
                user.getPhone(),
                user.getEmail(),
                user.getRole(),
                user.getDistrict(),
                user.getTaluka(),
                user.getVillage(),
                user.getLatitude(),
                user.getLongitude(),
                UserProfileResponse.parseSkills(user.getSkills()),
                user.getExpectedWage(),
                user.isAvailable(),
                user.getPreferredLanguage(),
                user.isMustChangePassword(),
                user.isBlocked(),
                user.isTest(),
                user.getCreatedAt(),
                rating.ratingAvg(),
                rating.ratingCount()
        );
    }
}
