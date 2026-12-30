package com.fakepay;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.time.Duration;
import java.util.Random;
import java.util.stream.LongStream;

import org.junit.jupiter.api.Test;

class ResponseDelayTest {

    private static final int SAMPLES = 100_000;

    @Test
    void 지연은_설정한_분포를_따른다() {
        Random random = new Random(1);
        ResponseDelay delay = new ResponseDelay(new FakePayProperties.Delay(
                Duration.ofMillis(200), Duration.ofSeconds(1), Duration.ofSeconds(3)), () -> random);

        long[] sorted = LongStream.generate(() -> delay.next().toNanos()).limit(SAMPLES).sorted().toArray();

        assertThat(millis(sorted[SAMPLES / 2])).isCloseTo(200, within(10.0));
        assertThat(millis(sorted[SAMPLES * 99 / 100])).isCloseTo(1000, within(50.0));
        assertThat(millis(sorted[SAMPLES - 1])).isLessThanOrEqualTo(3000);
    }

    private static double millis(long nanos) {
        return nanos / 1e6;
    }
}
