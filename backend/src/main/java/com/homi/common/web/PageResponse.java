package com.homi.common.web;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/** Page envelope for paginated lists (API.md §6.1). */
public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {

    public static <E, T> PageResponse<T> of(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(page.map(mapper).getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
