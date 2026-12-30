package com.notrevefc.store.catalog;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

/** 고객이 입력한 마킹. 선수를 고르거나 이름과 번호를 직접 입력한다. */
@PlayerOrCustomMarking(message = "선수를 고르거나 이름과 번호를 모두 입력해 주세요.")
public record MarkingChoice(
        Long playerId,

        @Pattern(regexp = "[A-Z][A-Z '-]{0,11}",
                message = "이름은 영문 대문자로 시작하고 영문 대문자, 공백, 하이픈, 아포스트로피로 12자 이내로 입력해 주세요.")
        String name,

        @Min(value = 1, message = "번호는 1 이상으로 입력해 주세요.")
        @Max(value = 99, message = "번호는 99 이하로 입력해 주세요.")
        Integer number) {

    public MarkingChoice {
        name = name == null ? null : name.strip();
    }
}
