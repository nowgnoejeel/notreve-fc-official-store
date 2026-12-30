package com.notrevefc.store.member.domain;

import java.time.Instant;
import java.util.Locale;

import com.notrevefc.store.member.Role;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
public class Member {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String email;

    private String passwordHash;

    private String name;

    // 지정하지 않으면 Hibernate가 MySQL의 enum 타입을 기대한다.
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private Role role;

    private Instant createdAt;

    private Long defaultAddressId;

    protected Member() {
    }

    public Member(String email, String passwordHash, String name, Role role) {
        this.email = normalizeEmail(email);
        this.passwordHash = passwordHash;
        this.name = name;
        this.role = role;
        this.createdAt = Instant.now();
    }

    /** 공백이나 대소문자만 다른 이메일을 같은 계정으로 다루기 위한 형식. */
    public static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    /** @param addressId 남은 배송지가 없으면 {@code null} */
    public void changeDefaultAddress(Long addressId) {
        this.defaultAddressId = addressId;
    }

    public boolean isDefaultAddress(long addressId) {
        return defaultAddressId != null && defaultAddressId == addressId;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getName() {
        return name;
    }

    public Role getRole() {
        return role;
    }

    public Long getDefaultAddressId() {
        return defaultAddressId;
    }
}
