package com.notrevefc.store.order.domain;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;

/** {@code 261230-7K3M9QXA}처럼 UTC 날짜와 무작위 8자로 된 주문 번호. 전체 주문 수를 짐작할 수 없다. */
final class OrderNumber {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyMMdd").withZone(ZoneOffset.UTC);
    /** 헷갈리는 0, 1, I, O는 쓰지 않는다. */
    private static final String LETTERS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final int RANDOM_LENGTH = 8;
    private static final SecureRandom RANDOM = new SecureRandom();

    private OrderNumber() {
    }

    static String generate(Instant orderedAt) {
        return DATE.format(orderedAt) + "-" + RANDOM.ints(RANDOM_LENGTH, 0, LETTERS.length())
                .mapToObj(index -> String.valueOf(LETTERS.charAt(index)))
                .collect(Collectors.joining());
    }
}
