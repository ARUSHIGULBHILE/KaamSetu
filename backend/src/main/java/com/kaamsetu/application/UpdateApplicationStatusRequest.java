package com.kaamsetu.application;

import jakarta.validation.constraints.NotBlank;

// Request payload for PUT /api/applications/{id}/status.
public record UpdateApplicationStatusRequest(
        @NotBlank(message = "Status is required")
        String status
) {
}
