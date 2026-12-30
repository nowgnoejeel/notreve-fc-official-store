package com.notrevefc.store.catalog;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

/** 선수 ID만 있거나, 이름과 번호가 모두 있어야 한다. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = PlayerOrCustomMarking.Validator.class)
@interface PlayerOrCustomMarking {

    String message();

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<PlayerOrCustomMarking, MarkingChoice> {

        @Override
        public boolean isValid(MarkingChoice value, ConstraintValidatorContext context) {
            boolean custom = value.playerId() == null;
            return (value.name() != null) == custom && (value.number() != null) == custom;
        }
    }
}
