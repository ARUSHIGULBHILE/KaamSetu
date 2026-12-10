package com.kaamsetu.common;

import org.springframework.data.domain.Page;

import java.util.List;

// Standard paginated JSON wrapper matching docs/api-contract.md.
public record PageResponse<T>(
        List<T> content,
        int number,
        int size,
        long totalElements,
        int totalPages
) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }
}
