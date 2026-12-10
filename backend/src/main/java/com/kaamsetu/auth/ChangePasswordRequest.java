package com.kaamsetu.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Request payload for POST /api/auth/change-password matching docs/api-contract.md.
public record ChangePasswordRequest(
        @NotBlank(message = "oldPassword is required")
        String oldPassword,

        @NotBlank(message = "newPassword is required")
        @Size(min = 8, max = 100, message = "newPassword must be between 8 and 100 characters")
        String newPassword
) {
}
