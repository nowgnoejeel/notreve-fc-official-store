package com.notrevefc.store.member;

import java.io.Serializable;

import org.springframework.security.core.AuthenticatedPrincipal;

/** 로그인한 회원. 컨트롤러에서 {@code @AuthenticationPrincipal}로 받는다. 세션에 저장된다. */
public record LoginMember(long id, Role role) implements AuthenticatedPrincipal, Serializable {

    /** 세션의 PRINCIPAL_NAME(100자)에 저장되므로 긴 이메일 대신 회원 ID를 쓴다. */
    @Override
    public String getName() {
        return String.valueOf(id);
    }
}
