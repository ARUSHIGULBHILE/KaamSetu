package com.kaamsetu.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Request payload for POST /api/auth/register matching docs/api-contract.md.
public record RegisterRequest(
        @NotBlank(message = "name is required")
        @Size(max = 100, message = "name must be at most 100 characters")
        String name,

        @NotBlank(message = "phone is required")
        @Pattern(regexp = "^[6-9]\\d{9}$", message = "phone must be a valid 10-digit Indian mobile number")
        String phone,

        @NotBlank(message = "password is required")
        @Size(min = 8, max = 100, message = "password must be between 8 and 100 characters")
        String password,

        @NotBlank(message = "role is required")
        String role,

        @NotBlank(message = "district is required")
        @Size(max = 100, message = "district must be at most 100 characters")
        String district,

        @NotBlank(message = "taluka is required")
        @Size(max = 100, message = "taluka must be at most 100 characters")
        String taluka,

        @NotBlank(message = "village is required")
        @Size(max = 100, message = "village must be at most 100 characters")
        String village,

        String inviteCode,

        String consentVersion,

        Boolean ageConfirmed,

        @Pattern(regexp = "^(mr|en)$", message = "preferredLanguage must be 'mr' or 'en'")
        String preferredLanguage
) {
}
