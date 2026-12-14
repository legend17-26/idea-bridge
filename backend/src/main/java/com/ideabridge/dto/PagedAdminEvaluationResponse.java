package com.ideabridge.dto;

import java.util.List;
import org.springframework.data.domain.Page;

public record PagedAdminEvaluationResponse(
        List<AdminEvaluationResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean hasNext,
        boolean hasPrevious
) {
    public static PagedAdminEvaluationResponse from(Page<AdminEvaluationResponse> pageData) {
        return new PagedAdminEvaluationResponse(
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
