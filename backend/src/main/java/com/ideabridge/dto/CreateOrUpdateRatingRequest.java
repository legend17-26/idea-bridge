package com.ideabridge.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CreateOrUpdateRatingRequest(
        @NotNull(message = "Star rating is required.")
        @Min(value = 1, message = "Star rating must be between 1 and 5.")
        @Max(value = 5, message = "Star rating must be between 1 and 5.")
        Integer rating
) {
}
