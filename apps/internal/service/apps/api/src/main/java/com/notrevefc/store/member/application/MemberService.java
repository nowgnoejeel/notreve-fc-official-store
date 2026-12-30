package com.notrevefc.store.member.application;

import com.notrevefc.store.common.BusinessException;
import com.notrevefc.store.member.Role;
import com.notrevefc.store.member.domain.Member;
import com.notrevefc.store.member.domain.MemberRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class MemberService {

    private static final String EMAIL_UNIQUE_KEY = "uk_member_email";

    private final MemberRepository members;
    private final PasswordEncoder passwordEncoder;

    MemberService(MemberRepository members, PasswordEncoder passwordEncoder) {
        this.members = members;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * 동시에 가입해도 한 건만 남도록 중복은 DB의 고유 제약으로 판단한다.
     * 느린 비밀번호 해시 계산 중에 DB 연결을 잡지 않도록 트랜잭션은 저장할 때만 연다.
     */
    public long signUp(String email, String rawPassword, String name) {
        Member member = new Member(email, passwordEncoder.encode(rawPassword), name, Role.CUSTOMER);
        try {
            return members.saveAndFlush(member).getId();
        } catch (DataIntegrityViolationException exception) {
            if (isEmailDuplicated(exception)) {
                throw new BusinessException(MemberErrorCode.EMAIL_DUPLICATED);
            }
            throw exception;
        }
    }

    /** 로그인한 뒤 회원이 없어졌으면 다시 로그인하게 한다. */
    public Member getLoginMember(long id) {
        return members.findById(id).orElseThrow(() -> new BusinessException(MemberErrorCode.LOGIN_REQUIRED));
    }

    private static boolean isEmailDuplicated(DataIntegrityViolationException exception) {
        return exception.getCause() instanceof ConstraintViolationException violation
                && violation.getConstraintName() != null
                && violation.getConstraintName().endsWith(EMAIL_UNIQUE_KEY);
    }
}
