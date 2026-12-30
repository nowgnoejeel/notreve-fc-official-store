package com.fakepay;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/** 실제 결제사처럼 대부분 빠르고 가끔 느린 지연을 로그 정규분포로 만든다. */
@Component
class ResponseDelay {

    /** 표준 정규분포에서 99%가 이 값보다 작다. */
    private static final double P99_Z = 2.326;

    private final Supplier<? extends RandomGenerator> random;
    private final double median;
    private final double sigma;
    private final double max;

    @Autowired
    ResponseDelay(FakePayProperties properties) {
        this(properties.delay(), ThreadLocalRandom::current);
    }

    ResponseDelay(FakePayProperties.Delay delay, Supplier<? extends RandomGenerator> random) {
        this.random = random;
        this.median = delay.median().toNanos();
        this.sigma = Math.log(delay.p99().toNanos() / median) / P99_Z;
        this.max = delay.max().toNanos();
    }

    Duration next() {
        return Duration.ofNanos((long) Math.min(max, median * Math.exp(sigma * random.get().nextGaussian())));
    }
}
