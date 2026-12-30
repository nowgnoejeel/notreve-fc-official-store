package com.notrevefc.store.member.domain;

import java.time.Instant;

import com.notrevefc.store.member.AddressDetails;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** 회원의 배송지. 기본 배송지인지는 {@link Member}가 안다. */
@Entity
@Table(name = "member_address")
public class Address {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long memberId;

    @Embedded
    private AddressDetails details;

    private Instant createdAt;

    protected Address() {
    }

    public Address(long memberId, AddressDetails details) {
        this.memberId = memberId;
        this.details = details;
        this.createdAt = Instant.now();
    }

    public void change(AddressDetails details) {
        this.details = details;
    }

    public Long getId() {
        return id;
    }

    public AddressDetails getDetails() {
        return details;
    }
}
