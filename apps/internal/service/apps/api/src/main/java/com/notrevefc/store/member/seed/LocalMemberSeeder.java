package com.notrevefc.store.member.seed;

import com.notrevefc.store.member.Role;
import com.notrevefc.store.member.domain.Member;
import com.notrevefc.store.member.domain.MemberRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** 로컬에서 바로 로그인해 볼 수 있는 예시 계정을 만든다. 비밀번호가 공개돼 있으므로 다른 환경에서는 만들지 않는다. */
@Component
@Profile("local")
public class LocalMemberSeeder implements ApplicationRunner {

    private static final String PASSWORD = "password1!";

    private final MemberRepository members;
    private final PasswordEncoder passwordEncoder;

    LocalMemberSeeder(MemberRepository members, PasswordEncoder passwordEncoder) {
        this.members = members;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        createIfAbsent("admin@notrevefc.local", "Sample Admin", Role.ADMIN);
        createIfAbsent("fan@notrevefc.local", "Sample Fan", Role.CUSTOMER);
    }

    private void createIfAbsent(String email, String name, Role role) {
        if (members.findByEmail(email).isEmpty()) {
            members.save(new Member(email, passwordEncoder.encode(PASSWORD), name, role));
        }
    }
}
