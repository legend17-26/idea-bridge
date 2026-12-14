package com.ideabridge.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateIdeaRequest(
        @NotBlank(message = "Idea title is required.")
        @Size(min = 5, max = 150, message = "Idea title must be between 5 and 150 characters.")
        String title,

        @NotBlank(message = "Description is required.")
        @Size(min = 10, max = 2000, message = "Description must be between 10 and 2000 characters.")
        String description,

        @NotBlank(message = "Problem statement is required.")
        @Size(min = 10, max = 2000, message = "Problem statement must be between 10 and 2000 characters.")
        String problemStatement,

        @NotBlank(message = "Proposed solution is required.")
        @Size(min = 10, max = 2000, message = "Proposed solution must be between 10 and 2000 characters.")
        String proposedSolution,

        @NotBlank(message = "Category is required.")
        @Size(max = 50, message = "Category must not exceed 50 characters.")
        String category,

        @NotBlank(message = "Expected impact is required.")
        @Size(min = 10, max = 2000, message = "Expected impact must be between 10 and 2000 characters.")
        String expectedImpact
) {
}
