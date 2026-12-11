package com.homi.pantry.application;

import java.util.List;
import java.util.function.Function;

import com.homi.common.error.ValidationException;
import com.homi.common.web.PageResponse;

/** One page of an already sorted list, in the API.md §6.1 envelope. */
public final class Pages {

    private Pages() {
    }

    public static void check(int page, int size, int maxSize) {
        if (page < 0 || size < 1 || size > maxSize) {
            throw ValidationException.ofField(page < 0 ? "page" : "size", "OUT_OF_RANGE", "This value is out of range.");
        }
    }

    public static <E, T> PageResponse<T> of(List<E> all, int page, int size, int maxSize, Function<E, T> mapper) {
        check(page, size, maxSize);
        int from = (int) Math.min((long) page * size, all.size());
        int to = Math.min(from + size, all.size());
        int totalPages = (all.size() + size - 1) / size;
        return new PageResponse<>(all.subList(from, to).stream().map(mapper).toList(), page, size, all.size(),
                totalPages);
    }
}
