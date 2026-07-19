package com.medical.health.common;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/**
 * Transport-neutral page envelope. Keeps Spring Data's {@code Page} out of the API contract so the
 * paging shape stays stable even if the persistence layer changes.
 *
 * @param content    items on the current page
 * @param page       zero-based page index
 * @param size       requested page size
 * @param totalItems total items across all pages
 * @param totalPages total number of pages
 * @param last       whether this is the final page
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalItems,
        int totalPages,
        boolean last
) {

    /**
     * Converts a Spring Data page, mapping each element through {@code mapper}.
     */
    public static <E, T> PageResponse<T> from(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(
                page.getContent().stream().map(mapper).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast()
        );
    }
}
