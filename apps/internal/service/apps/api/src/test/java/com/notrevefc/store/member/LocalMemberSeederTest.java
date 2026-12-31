package com.notrevefc.store.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.member.domain.Member;
import com.notrevefc.store.member.domain.MemberRepository;
import com.notrevefc.store.member.seed.LocalMemberSeeder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

class LocalMemberSeederTest {

    @Nested
    @IntegrationTest
    @ActiveProfiles("local")
    class 로컬_프로필 {

        @Autowired
        LocalMemberSeeder seeder;

        @Autowired
        MemberRepository members;

        @Autowired
        PasswordEncoder passwordEncoder;

        @Autowired
        JdbcTemplate jdbc;

        @BeforeEach
        void 회원을_비운다() {
            jdbc.update("delete from member");
        }

        @Test
        void 로컬에서는_예시_계정을_한_번만_만든다() {
            seeder.run(new DefaultApplicationArguments());
            seeder.run(new DefaultApplicationArguments());

            assertThat(members.findAll())
                    .extracting(Member::getEmail, Member::getName, Member::getRole)
                    .containsExactlyInAnyOrder(
                            tuple("admin@notrevefc.local", "Sample Admin", Role.ADMIN),
                            tuple("fan@notrevefc.local", "Sample Fan", Role.CUSTOMER));
            assertThat(members.findAll())
                    .allMatch(member -> passwordEncoder.matches("password1!", member.getPasswordHash()));
        }
    }

    @Nested
    @IntegrationTest
    class 기본_프로필 {

        @Autowired
        ApplicationContext context;

        @Test
        void 기본_프로필에는_예시_계정_생성기가_없다() {
            assertThat(context.getBeanNamesForType(LocalMemberSeeder.class)).isEmpty();
        }
    }
}
