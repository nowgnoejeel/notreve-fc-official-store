package com.notreve.store.member.web;

import com.notreve.store.member.Role;
import com.notreve.store.member.domain.Member;

record MemberResponse(long id, String email, String name, Role role) {

    static MemberResponse from(Member member) {
        return new MemberResponse(member.getId(), member.getEmail(), member.getName(), member.getRole());
    }
}
