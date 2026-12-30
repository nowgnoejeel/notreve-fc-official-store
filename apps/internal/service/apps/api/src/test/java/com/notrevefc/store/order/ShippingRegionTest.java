package com.notrevefc.store.order;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.Locale;

import com.notrevefc.store.order.domain.ShippingRegion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ShippingRegionTest {

    @ParameterizedTest
    @CsvSource({"GB, 495", "FR, 1000", "JE, 1000", "KR, 1500", "US, 1500", "RU, 1500"})
    void 나라로_배송비를_정한다(String countryCode, int fee) {
        assertThat(ShippingRegion.of(countryCode).fee()).isEqualTo(fee);
    }

    /** 목록에 잘못된 코드가 있으면 48곳보다 적게 나온다. */
    @Test
    void 유럽_48곳은_모두_ISO_코드다() {
        assertThat(Arrays.stream(Locale.getISOCountries())
                .filter(code -> ShippingRegion.of(code) == ShippingRegion.EUROPE)).hasSize(48);
    }
}
