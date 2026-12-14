package com.ideabridge.dto;

import java.util.List;
import org.springframework.data.domain.Page;

public record PagedModerationLogResponse(
        List<ModerationLogResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean hasNext,
        boolean hasPrevious
) {
    public static PagedModerationLogResponse from(Page<ModerationLogResponse> pageData) {
        return new PagedModerationLogResponse(
                pageData.getContent(),
                pageData.getNumber(),
                pageData.getSize(),
                pageData.getTotalElements(),
                pageData.getTotalPages(),
                pageData.hasNext(),
                pageData.hasPrevious()
        );
    }
}
