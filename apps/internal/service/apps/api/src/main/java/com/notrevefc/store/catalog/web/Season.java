package com.notrevefc.store.catalog.web;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

/** {@code 2026-27}처럼 이어지는 두 해로 적은 시즌. {@code null}은 검사하지 않는다. */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = Season.Validator.class)
@interface Season {

    String message() default "Season must be two consecutive years, such as 2026-27.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<Season, String> {

        private static final Pattern FORMAT = Pattern.compile("([0-9]{4})-([0-9]{2})");

        @Override
        public boolean isValid(String value, ConstraintValidatorContext context) {
            if (value == null) {
                return true;
            }
            Matcher matcher = FORMAT.matcher(value);
            return matcher.matches()
                    && (Integer.parseInt(matcher.group(1)) + 1) % 100 == Integer.parseInt(matcher.group(2));
        }
    }
}
