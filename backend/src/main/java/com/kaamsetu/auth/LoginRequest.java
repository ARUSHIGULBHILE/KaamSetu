package com.kaamsetu.auth;

import jakarta.validation.constraints.NotBlank;

// Request payload for POST /api/auth/login matching docs/api-contract.md.
public record LoginRequest(
        @NotBlank(message = "phone is required")
        String phone,

        @NotBlank(message = "password is required")
        String password
) {
}
