package com.kaamsetu.user;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

// Request payload for PUT /api/users/me containing only user-editable profile fields.
public record UpdateProfileRequest(
        @NotBlank(message = "name is required")
        @Size(max = 100, message = "name must be at most 100 characters")
        String name,

        @Email(message = "email must be a valid email address")
        @Size(max = 255, message = "email must be at most 255 characters")
        String email,

        @NotBlank(message = "district is required")
        @Size(max = 100, message = "district must be at most 100 characters")
        String district,

        @NotBlank(message = "taluka is required")
        @Size(max = 100, message = "taluka must be at most 100 characters")
        String taluka,

        @NotBlank(message = "village is required")
        @Size(max = 100, message = "village must be at most 100 characters")
        String village,

        List<String> skills,

        @Min(value = 0, message = "expectedWage must be 0 or greater")
        Integer expectedWage,

        Boolean isAvailable,

        @Pattern(regexp = "^(mr|en)$", message = "preferredLanguage must be 'mr' or 'en'")
        String preferredLanguage,

        @DecimalMin(value = "-90.000000", message = "latitude must be between -90 and 90")
        @DecimalMax(value = "90.000000", message = "latitude must be between -90 and 90")
        BigDecimal latitude,

        @DecimalMin(value = "-180.000000", message = "longitude must be between -180 and 180")
        @DecimalMax(value = "180.000000", message = "longitude must be between -180 and 180")
        BigDecimal longitude
) {
}
