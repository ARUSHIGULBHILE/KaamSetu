package com.kaamsetu.job;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

// Request payload for creating or editing a job.
public record JobRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 150, message = "Title must be at most 150 characters")
        String title,

        @NotBlank(message = "Description is required")
        String description,

        @NotNull(message = "Category is required")
        JobCategory category,

        @NotNull(message = "Wage is required")
        @Min(value = 1, message = "Wage must be greater than 0")
        Integer wage,

        @NotNull(message = "Wage type is required")
        WageType wageType,

        @NotBlank(message = "District is required")
        @Size(max = 100, message = "District must be at most 100 characters")
        String district,

        @NotBlank(message = "Taluka is required")
        @Size(max = 100, message = "Taluka must be at most 100 characters")
        String taluka,

        @NotBlank(message = "Village is required")
        @Size(max = 100, message = "Village must be at most 100 characters")
        String village,

        @DecimalMin(value = "-90.000000", message = "Latitude must be >= -90")
        @DecimalMax(value = "90.000000", message = "Latitude must be <= 90")
        BigDecimal latitude,

        @DecimalMin(value = "-180.000000", message = "Longitude must be >= -180")
        @DecimalMax(value = "180.000000", message = "Longitude must be <= 180")
        BigDecimal longitude,

        @NotNull(message = "Job date is required")
        @FutureOrPresent(message = "Job date cannot be in the past")
        LocalDate jobDate,

        @NotNull(message = "Workers required is required")
        @Min(value = 1, message = "Workers required must be at least 1")
        Integer workersRequired
) {
}
