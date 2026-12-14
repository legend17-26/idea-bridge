package com.ideabridge.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Mandatory reason payload for all moderation actions (block, unblock, hide, restore).
 */
public record ModerationActionRequest(
        @NotBlank(message = "A moderation reason is required.")
        @Size(min = 5, max = 500, message = "Moderation reason must be between 5 and 500 characters.")
        String reason
) {
}
