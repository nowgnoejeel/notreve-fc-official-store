package com.notrevefc.store.member;

import jakarta.persistence.Embeddable;
import org.jspecify.annotations.Nullable;

/**
 * 전 세계에서 쓰는 국제 주소 형식.
 *
 * @param countryCode ISO 3166-1 alpha-2 대문자
 * @param address2 없으면 {@code null}
 * @param state 없는 나라는 {@code null}
 * @param postalCode 없는 나라는 {@code null}
 */
@Embeddable
public record AddressDetails(
        String recipient,
        String phone,
        String countryCode,
        String address1,
        @Nullable String address2,
        String city,
        @Nullable String state,
        @Nullable String postalCode) {
}
