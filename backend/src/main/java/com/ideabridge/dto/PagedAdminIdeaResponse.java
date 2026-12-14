package com.ideabridge.dto;

import java.util.List;
import org.springframework.data.domain.Page;

public record PagedAdminIdeaResponse(
        List<AdminIdeaResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean hasNext,
        boolean hasPrevious
) {
    public static PagedAdminIdeaResponse from(Page<AdminIdeaResponse> pageData) {
        return new PagedAdminIdeaResponse(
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
