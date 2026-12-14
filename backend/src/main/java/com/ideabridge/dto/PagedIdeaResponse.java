package com.ideabridge.dto;

import java.util.List;
import org.springframework.data.domain.Page;

public record PagedIdeaResponse(
        List<IdeaResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    public static PagedIdeaResponse from(Page<IdeaResponse> pageResult) {
        return new PagedIdeaResponse(
                pageResult.getContent(),
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages()
        );
    }
}
