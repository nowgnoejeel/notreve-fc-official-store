package com.notrevefc.store.order.domain;

import java.util.Set;

/** 배송비를 정하는 지역. 배송비는 주문마다 한 번 받는다. */
public enum ShippingRegion {

    UK(495),
    EUROPE(1000),
    WORLD(1500);

    /** EU와 주변국. 영국령 채널 제도와 맨섬도 유럽 요금이다. */
    private static final Set<String> EUROPEAN_COUNTRIES = Set.of(
            "AD", "AL", "AT", "AX", "BA", "BE", "BG", "CH", "CY", "CZ", "DE", "DK", "EE", "ES", "FI", "FO", "FR", "GG",
            "GI", "GR", "HR", "HU", "IE", "IM", "IS", "IT", "JE", "LI", "LT", "LU", "LV", "MC", "MD", "ME", "MK", "MT",
            "NL", "NO", "PL", "PT", "RO", "RS", "SE", "SI", "SK", "SM", "UA", "VA");

    private final int fee;

    ShippingRegion(int fee) {
        this.fee = fee;
    }

    /** @param countryCode ISO 3166-1 alpha-2 대문자 */
    public static ShippingRegion of(String countryCode) {
        if (countryCode.equals("GB")) {
            return UK;
        }
        return EUROPEAN_COUNTRIES.contains(countryCode) ? EUROPE : WORLD;
    }

    /** 펜스 단위 배송비. */
    public int fee() {
        return fee;
    }
}
