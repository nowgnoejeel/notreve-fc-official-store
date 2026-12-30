package com.notrevefc.store.member.security;

import java.util.Collection;
import java.util.List;

import com.notrevefc.store.member.LoginMember;
import com.notrevefc.store.member.domain.Member;
import com.notrevefc.store.member.domain.MemberRepository;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
class MemberUserDetailsService implements UserDetailsService {

    private final MemberRepository members;

    MemberUserDetailsService(MemberRepository members) {
        this.members = members;
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        return members.findByEmail(email)
                .map(MemberUserDetails::from)
                .orElseThrow(() -> new UsernameNotFoundException("가입되지 않은 이메일"));
    }

    /** 비밀번호를 확인할 때만 쓴다. 해시가 세션에 남지 않도록 인증 뒤에는 {@link LoginMember}만 남긴다. */
    record MemberUserDetails(LoginMember loginMember, String email, String passwordHash) implements UserDetails {

        private static MemberUserDetails from(Member member) {
            return new MemberUserDetails(new LoginMember(member.getId(), member.getRole()), member.getEmail(),
                    member.getPasswordHash());
        }

        @Override
        public Collection<? extends GrantedAuthority> getAuthorities() {
            return List.of(new SimpleGrantedAuthority("ROLE_" + loginMember.role()));
        }

        @Override
        public String getUsername() {
            return email;
        }

        @Override
        public String getPassword() {
            return passwordHash;
        }
    }
}
