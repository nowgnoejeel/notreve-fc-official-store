package com.notrevefc.store.catalog.web;

import jakarta.validation.constraints.NotNull;

/** 시즌이 꼭 필요한 목록의 조건. */
record SeasonQuery(@NotNull(message = "시즌을 입력해 주세요.") @Season String season) {
}
