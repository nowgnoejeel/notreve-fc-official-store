package com.notrevefc.store.catalog;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

/** 고객이 입력한 마킹. 선수를 고르거나 이름과 번호를 직접 입력한다. */
@PlayerOrCustomMarking(message = "Please choose a player, or enter both a name and a number.")
public record MarkingChoice(
        Long playerId,

        @Pattern(regexp = "[A-Z][A-Z '-]{0,11}",
                message = "Name must start with a capital letter and use up to 12 capital letters, spaces, hyphens or "
                        + "apostrophes.")
        String name,

        @Min(value = 1, message = "Number must be at least 1.")
        @Max(value = 99, message = "Number must be 99 or less.")
        Integer number) {

    public MarkingChoice {
        name = name == null ? null : name.strip();
    }
}
