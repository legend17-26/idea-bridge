package com.ideabridge.service;

import java.util.List;

public final class IdeaCategory {

    public static final List<String> ALLOWED_CATEGORIES = List.of(
            "Technology",
            "Education",
            "Healthcare",
            "Environment",
            "Business",
            "Social Innovation"
    );

    private IdeaCategory() {
    }

    public static String normalizeAndValidate(String rawCategory) {
        if (rawCategory == null || rawCategory.isBlank()) {
            throw new InvalidCategoryException("Category is required.");
        }
        String trimmed = rawCategory.trim();
        for (String allowed : ALLOWED_CATEGORIES) {
            if (allowed.equalsIgnoreCase(trimmed)) {
                return allowed;
            }
        }
        throw new InvalidCategoryException(
                "Invalid category. Choose one of: " + String.join(", ", ALLOWED_CATEGORIES) + "."
        );
    }
}
