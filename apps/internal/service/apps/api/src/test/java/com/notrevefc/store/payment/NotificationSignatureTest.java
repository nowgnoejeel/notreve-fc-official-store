package com.notrevefc.store.payment;

import static com.notrevefc.store.payment.TestSignature.sign;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import com.notrevefc.store.common.BusinessException;
import com.notrevefc.store.payment.web.NotificationSignature;
import org.junit.jupiter.api.Test;

class NotificationSignatureTest {

    private static final String SECRET = "secret";
    private static final String BODY = "{\"reference\": \"결제-1\"}";
    private static final Instant NOW = Instant.parse("2026-12-31T12:00:00Z");

    private final NotificationSignature signature = new NotificationSignature(SECRET);

    @Test
    void 올바른_서명은_통과한다() {
        assertThatCode(() -> verify(sign(SECRET, NOW, BODY), BODY)).doesNotThrowAnyException();
        assertThatCode(() -> verify(sign(SECRET, NOW.minusSeconds(300), BODY), BODY)).doesNotThrowAnyException();
    }

    /** 두 서버가 함께 틀리지 않도록 다른 도구(openssl)로 계산한 값과 비교한다. */
    @Test
    void 미리_계산한_서명과_같다() {
        assertThatCode(() -> verify("t=1798718400,v1=709ccbdceddc75485845475963af729f9e927bbb08ccb805fd445a1031e38332",
                BODY)).doesNotThrowAnyException();
    }

    @Test
    void 위조됐거나_오래된_서명은_거절한다() {
        String valid = sign(SECRET, NOW, BODY);

        assertInvalid(sign("other", NOW, BODY), BODY);
        assertInvalid(valid, BODY + " ");
        assertInvalid(valid.replace("t=" + NOW.getEpochSecond(), "t=" + (NOW.getEpochSecond() - 1)), BODY);
        assertInvalid(sign(SECRET, NOW.minusSeconds(301), BODY), BODY);
    }

    @Test
    void 형식이_틀린_서명은_거절한다() {
        String valid = sign(SECRET, NOW, BODY);

        for (String header : new String[] {null, "", "t=,v1=", "t=abc,v1=abc", valid.substring(0, valid.length() - 1),
                valid + "0", valid.substring(valid.indexOf("v1=")), "t=99999999999999999999" + valid.substring(12),
                valid.substring(0, valid.length() - 1) + "g"}) {
            assertInvalid(header, BODY);
        }
    }

    /** 비밀 값을 빠뜨린 채 실행되지 않게 한다. */
    @Test
    void 비밀_값은_비울_수_없다() {
        assertThatIllegalArgumentException().isThrownBy(() -> new NotificationSignature(""));
    }

    private void assertInvalid(String header, String body) {
        assertThatThrownBy(() -> verify(header, body)).as("서명 %s", header)
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.errorCode().code())
                                .isEqualTo("INVALID_SIGNATURE"));
    }

    private void verify(String header, String body) {
        signature.verify(header, body.getBytes(StandardCharsets.UTF_8), NOW);
    }
}
