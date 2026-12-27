package com.hrm.api.shared.web;

import com.hrm.api.shared.config.HrmProperties;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

/** Converts 1-based API paging parameters into a bounded {@link Pageable} using runtime settings. */
@Component
public class Paging {

    private final HrmProperties.Limits limits;

    public Paging(HrmProperties properties) {
        this.limits = properties.limits();
    }

    public Pageable of(int page, Integer pageSize, Sort sort) {
        int safePage = Math.max(1, page);
        int requested = pageSize == null || pageSize <= 0 ? limits.defaultPageSize() : pageSize;
        int safeSize = Math.max(1, Math.min(requested, limits.maxPageSize()));
        return PageRequest.of(safePage - 1, safeSize, sort);
    }

    public int defaultPageSize() {
        return limits.defaultPageSize();
    }

    public int maxPageSize() {
        return limits.maxPageSize();
    }
}
