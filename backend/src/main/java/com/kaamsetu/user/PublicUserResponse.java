package com.kaamsetu.user;

import java.util.List;

// Public user profile for GET /api/users/{id}; omits phone, email, latitude, longitude, and mustChangePassword.
public record PublicUserResponse(
        Long id,
        String name,
        Role role,
        String district,
        String taluka,
        String village,
        List<String> skills,
        Integer expectedWage,
        boolean isAvailable,
        String preferredLanguage,
        double ratingAvg,
        long ratingCount
) {

    public static PublicUserResponse from(User user, RatingProvider.RatingSummary rating) {
        return new PublicUserResponse(
                user.getId(),
                user.getName(),
                user.getRole(),
                user.getDistrict(),
                user.getTaluka(),
                user.getVillage(),
                UserProfileResponse.parseSkills(user.getSkills()),
                user.getExpectedWage(),
                user.isAvailable(),
                user.getPreferredLanguage(),
                rating.ratingAvg(),
                rating.ratingCount()
        );
    }
}
