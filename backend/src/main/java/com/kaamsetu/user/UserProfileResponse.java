package com.kaamsetu.user;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

// Logged-in user's own profile shape matching docs/api-contract.md.
public record UserProfileResponse(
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
        double ratingAvg,
        long ratingCount
) {

    public static UserProfileResponse from(User user, RatingProvider.RatingSummary rating) {
        return new UserProfileResponse(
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
                parseSkills(user.getSkills()),
                user.getExpectedWage(),
                user.isAvailable(),
                user.getPreferredLanguage(),
                user.isMustChangePassword(),
                rating.ratingAvg(),
                rating.ratingCount()
        );
    }

    public static List<String> parseSkills(String rawSkills) {
        if (rawSkills == null || rawSkills.isBlank()) {
            return List.of();
        }
        return Arrays.stream(rawSkills.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
