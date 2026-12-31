package com.notrevefc.store.member;

import com.notrevefc.store.member.application.MemberService;
import org.springframework.stereotype.Service;

/** 다른 모듈이 쓰는 회원 기능. */
@Service
public class Members {

    private final MemberService memberService;

    Members(MemberService memberService) {
        this.memberService = memberService;
    }

    public String email(long memberId) {
        return memberService.getEmail(memberId);
    }
}
