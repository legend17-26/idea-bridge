package com.ideabridge.dto;

import java.util.List;
import org.springframework.data.domain.Page;

public record PagedOwnerFeedbackResponse(
        List<IdeaOwnerFeedbackResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    public static PagedOwnerFeedbackResponse from(Page<IdeaOwnerFeedbackResponse> pageResult) {
        return new PagedOwnerFeedbackResponse(
                pageResult.getContent(),
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages()
        );
    }
}
