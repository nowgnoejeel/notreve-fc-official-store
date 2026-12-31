package com.notrevefc.store.common;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** 목록 API의 페이지 조건. 컨트롤러에서 {@code @Valid}로 받는다. */
public record PageQuery(
        @Min(value = 0, message = "Page must be 0 or more.")
        @Max(value = 100_000, message = "Page must be 100,000 or less.")
        Integer page,

        @Min(value = 1, message = "Page size must be at least 1.")
        @Max(value = 60, message = "Page size must be 60 or less.")
        Integer pageSize) {

    private static final int DEFAULT_PAGE_SIZE = 24;

    public PageQuery {
        page = page == null ? 0 : page;
        pageSize = pageSize == null ? DEFAULT_PAGE_SIZE : pageSize;
    }

    public Pageable toPageable(Sort sort) {
        return PageRequest.of(page, pageSize, sort);
    }
}
