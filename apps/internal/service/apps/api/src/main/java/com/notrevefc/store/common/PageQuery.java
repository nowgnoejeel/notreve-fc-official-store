package com.notrevefc.store.common;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** 목록 API의 페이지 조건. 컨트롤러에서 {@code @Valid}로 받는다. */
public record PageQuery(
        @Min(value = 0, message = "페이지는 0 이상으로 입력해 주세요.")
        @Max(value = 100_000, message = "페이지는 100000 이하로 입력해 주세요.")
        Integer page,

        @Min(value = 1, message = "페이지 크기는 1 이상으로 입력해 주세요.")
        @Max(value = 60, message = "페이지 크기는 60 이하로 입력해 주세요.")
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
