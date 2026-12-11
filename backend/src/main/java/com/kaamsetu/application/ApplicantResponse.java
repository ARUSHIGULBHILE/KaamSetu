package com.kaamsetu.application;

import com.kaamsetu.user.RatingProvider;
import com.kaamsetu.user.Role;
import com.kaamsetu.user.User;
import com.kaamsetu.user.UserProfileResponse;

import java.util.List;

// Worker summary inside ApplicationResponse; phone is exposed only when ACCEPTED and not deleted.
public record ApplicantResponse(
        Long id,
        String name,
        String phone,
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

    public static ApplicantResponse from(
            Long workerId,
            User worker,
            RatingProvider.RatingSummary rating,
            ApplicationStatus applicationStatus) {
        if (worker == null || worker.getDeletedAt() != null) {
            return new ApplicantResponse(
                    workerId,
                    ApplicationService.DELETED_USER_NAME,
                    null,
                    Role.WORKER,
                    "",
                    "",
                    "",
                    List.of(),
                    null,
                    false,
                    "mr",
                    rating.ratingAvg(),
                    rating.ratingCount()
            );
        }
        String phone = applicationStatus == ApplicationStatus.ACCEPTED ? worker.getPhone() : null;
        return new ApplicantResponse(
                worker.getId(),
                worker.getName(),
                phone,
                worker.getRole(),
                worker.getDistrict(),
                worker.getTaluka(),
                worker.getVillage(),
                UserProfileResponse.parseSkills(worker.getSkills()),
                worker.getExpectedWage(),
                worker.isAvailable(),
                worker.getPreferredLanguage(),
                rating.ratingAvg(),
                rating.ratingCount()
        );
    }
}
