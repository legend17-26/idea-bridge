package com.ideabridge.dto;

import java.util.List;
import org.springframework.data.domain.Page;

public record PagedAdminUserResponse(
        List<AdminUserResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean hasNext,
        boolean hasPrevious
) {
    public static PagedAdminUserResponse from(Page<AdminUserResponse> pageData) {
        return new PagedAdminUserResponse(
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
