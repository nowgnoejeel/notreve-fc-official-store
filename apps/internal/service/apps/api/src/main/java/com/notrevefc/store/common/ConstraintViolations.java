package com.notrevefc.store.common;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;

/** DB 제약 위반을 업무 오류로 바꿀 때, 어떤 제약을 어겼는지 확인한다. */
public final class ConstraintViolations {

    private ConstraintViolations() {
    }

    public static boolean isViolationOf(DataIntegrityViolationException exception, String constraintName) {
        // MySQL은 이름 앞에 테이블 이름을 붙여 알려준다.
        return exception.getCause() instanceof ConstraintViolationException violation
                && violation.getConstraintName() != null
                && violation.getConstraintName().endsWith(constraintName);
    }
}
