package com.hrm.api.shared.web;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/** Stable, 1-based paging envelope returned by list endpoints. */
public record PagedResult<T>(
    List<T> items,
    int page,
    int pageSize,
    long totalCount,
    int totalPages
) {

    public static <T> PagedResult<T> of(List<T> items, int page, int pageSize, long totalCount) {
        int pages = pageSize <= 0 ? 0 : (int) Math.ceil(totalCount / (double) pageSize);
        return new PagedResult<>(items, page, pageSize, totalCount, pages);
    }

    public static <T> PagedResult<T> from(Page<T> page) {
        return new PagedResult<>(page.getContent(), page.getNumber() + 1, page.getSize(),
            page.getTotalElements(), page.getTotalPages());
    }

    public static <E, T> PagedResult<T> from(Page<E> page, Function<E, T> mapper) {
        return from(page.map(mapper));
    }
}
