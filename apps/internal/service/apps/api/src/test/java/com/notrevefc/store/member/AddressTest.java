package com.notrevefc.store.member;

import static com.notrevefc.store.CsrfCookie.csrfCookie;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.jayway.jsonpath.JsonPath;
import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.member.domain.Member;
import com.notrevefc.store.member.domain.MemberRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@IntegrationTest
class AddressTest {

    private static final String ADDRESSES = "/api/members/me/addresses";
    private static final String PASSWORD = "password1!";

    private static final String GB = """
            {"recipient": "Alex Smith", "phone": "+44 20 7946 0958", "countryCode": "GB",
             "address1": "1 Goodison Road", "address2": "Flat 2", "city": "Liverpool",
             "state": "Merseyside", "postalCode": "L4 4EL"}
            """;
    private static final String KR = """
            {"recipient": "김팬", "phone": "+82 10-0000-0000", "countryCode": "KR",
             "address1": "세종대로 110", "address2": "101동 1001호", "city": "서울특별시",
             "state": "중구", "postalCode": "04524"}
            """;
    private static final String US = """
            {"recipient": "Sam Lee", "phone": "+1 212-555-0100", "countryCode": "US",
             "address1": "350 5th Ave", "address2": "Floor 3", "city": "New York",
             "state": "NY", "postalCode": "10118"}
            """;
    private static final String HK = """
            {"recipient": "Chan Tai Man", "phone": "+852 5555 0100", "countryCode": "HK",
             "address1": "1 Queen's Road Central", "city": "Hong Kong"}
            """;

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    MemberRepository members;

    @Autowired
    PasswordEncoder passwordEncoder;

    private Cookie session;

    @BeforeEach
    void 로그인한다() throws Exception {
        jdbc.update("delete from member");
        session = login("fan@example.com");
    }

    /** 다른 테스트가 회원을 지울 수 있도록 배송지를 남기지 않는다. */
    @AfterEach
    void 배송지를_비운다() {
        jdbc.update("update member set default_address_id = null");
        jdbc.update("delete from member_address");
    }

    @Test
    void 여러_나라의_주소를_저장한다() throws Exception {
        for (String address : List.of(GB, KR, US)) {
            add(address).andExpect(status().isCreated()).andExpect(content().json(address));
        }

        list().andExpect(status().isOk())
                .andExpect(content().json("[%s, %s, %s]".formatted(GB, KR, US)));
    }

    @Test
    void 주와_우편번호가_없는_주소도_저장한다() throws Exception {
        add(HK).andExpect(status().isCreated());

        list().andExpect(jsonPath("$[0].countryCode").value("HK"))
                .andExpect(jsonPath("$[0].address2").value(nullValue()))
                .andExpect(jsonPath("$[0].state").value(nullValue()))
                .andExpect(jsonPath("$[0].postalCode").value(nullValue()));
    }

    @Test
    void 앞뒤_공백을_지우고_비어_있는_선택_항목은_null로_저장한다() throws Exception {
        add("""
                {"recipient": " 김팬 ", "phone": " 010 ", "countryCode": " KR ", "address1": " 세종대로 110 ",
                 "address2": "  ", "city": " 서울 ", "state": "", "postalCode": " 04524 "}
                """).andExpect(status().isCreated());

        assertThat(jdbc.queryForMap("select * from member_address"))
                .containsEntry("recipient", "김팬")
                .containsEntry("phone", "010")
                .containsEntry("country_code", "KR")
                .containsEntry("address1", "세종대로 110")
                .containsEntry("address2", null)
                .containsEntry("city", "서울")
                .containsEntry("state", null)
                .containsEntry("postal_code", "04524");
    }

    @ParameterizedTest
    @ValueSource(strings = {"ZZ", "gb", "GBR", ""})
    void 없는_국가_코드는_거절한다(String countryCode) throws Exception {
        add(GB.replace("\"GB\"", '"' + countryCode + '"'))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("countryCode"))
                .andExpect(jsonPath("$.errors[0].message").isNotEmpty());
    }

    @Test
    void 필수_항목이_없으면_거절한다() throws Exception {
        add("{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(
                        containsInAnyOrder("recipient", "phone", "countryCode", "address1", "city")));
    }

    @Test
    void 길이_제한까지만_저장한다() throws Exception {
        add(addressOfLength(0)).andExpect(status().isCreated());

        add(addressOfLength(1)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(containsInAnyOrder(
                        "recipient", "phone", "address1", "address2", "city", "state", "postalCode")));
    }

    @Test
    void 첫_배송지는_기본_배송지가_된다() throws Exception {
        add(GB).andExpect(jsonPath("$.isDefault").value(true));
        add(KR).andExpect(jsonPath("$.isDefault").value(false));

        list().andExpect(jsonPath("$[*].isDefault").value(contains(true, false)));
    }

    @Test
    void 배송지를_수정해도_기본_배송지는_그대로다() throws Exception {
        long first = addedId(GB);
        long second = addedId(KR);

        send(put(ADDRESSES + "/" + first).content(US))
                .andExpect(status().isOk())
                .andExpect(content().json(US))
                .andExpect(jsonPath("$.id").value(first))
                .andExpect(jsonPath("$.isDefault").value(true));
        send(put(ADDRESSES + "/" + second).content(HK))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isDefault").value(false));

        list().andExpect(content().json("[%s, %s]".formatted(US, HK)))
                .andExpect(jsonPath("$[1].state").value(nullValue()));
    }

    @Test
    void 기본_배송지를_바꾸면_하나만_기본이다() throws Exception {
        addedId(GB);
        long second = addedId(KR);
        addedId(US);

        send(put(ADDRESSES + "/" + second + "/default")).andExpect(status().isNoContent());

        list().andExpect(jsonPath("$[*].isDefault").value(contains(false, true, false)));
    }

    @Test
    void 기본_배송지를_지우면_최근에_추가한_배송지가_기본이_된다() throws Exception {
        long first = addedId(GB);
        long second = addedId(KR);
        long third = addedId(US);

        send(delete(ADDRESSES + "/" + first)).andExpect(status().isNoContent());

        list().andExpect(jsonPath("$[*].id").value(contains((int) second, (int) third)))
                .andExpect(jsonPath("$[*].isDefault").value(contains(false, true)));
    }

    @Test
    void 기본이_아닌_배송지를_지우면_기본_배송지는_그대로다() throws Exception {
        long first = addedId(GB);
        long second = addedId(KR);
        addedId(US);

        send(delete(ADDRESSES + "/" + second)).andExpect(status().isNoContent());

        list().andExpect(jsonPath("$[*].isDefault").value(contains(true, false)))
                .andExpect(jsonPath("$[0].id").value(first));
    }

    @Test
    void 마지막_배송지를_지운_뒤_추가하면_다시_기본이_된다() throws Exception {
        long only = addedId(GB);

        send(delete(ADDRESSES + "/" + only)).andExpect(status().isNoContent());
        list().andExpect(jsonPath("$.length()").value(0));

        add(KR).andExpect(status().isCreated()).andExpect(jsonPath("$.isDefault").value(true));
    }

    @Test
    void 열한_번째_배송지는_거절한다() throws Exception {
        for (int i = 0; i < 10; i++) {
            add(GB).andExpect(status().isCreated());
        }

        add(GB).andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("ADDRESS_LIMIT_EXCEEDED"));

        assertThat(addressCount()).isEqualTo(10);
    }

    @Test
    void 아홉_개일_때_동시에_추가해도_10개를_넘지_않는다() throws Exception {
        for (int i = 0; i < 9; i++) {
            add(GB).andExpect(status().isCreated());
        }

        int requests = 5;
        CountDownLatch start = new CountDownLatch(1);
        List<Integer> statuses = new ArrayList<>();
        try (var executor = Executors.newFixedThreadPool(requests)) {
            List<Future<Integer>> futures = new ArrayList<>();
            for (int i = 0; i < requests; i++) {
                futures.add(executor.submit(() -> {
                    start.await();
                    return add(GB).andReturn().getResponse().getStatus();
                }));
            }
            start.countDown();
            for (Future<Integer> future : futures) {
                statuses.add(future.get());
            }
        }

        assertThat(Collections.frequency(statuses, 201)).isEqualTo(1);
        assertThat(Collections.frequency(statuses, 409)).isEqualTo(4);
        assertThat(addressCount()).isEqualTo(10);
    }

    @Test
    void 다른_회원의_배송지는_404다() throws Exception {
        long othersId = addedId(GB);
        addedId(US);
        List<Map<String, Object>> addressesBefore = jdbc.queryForList("select * from member_address");
        List<Map<String, Object>> membersBefore = jdbc.queryForList("select * from member order by id");

        session = login("rival@example.com");
        list().andExpect(jsonPath("$.length()").value(0));
        for (MockHttpServletRequestBuilder request : List.of(
                put(ADDRESSES + "/" + othersId).content(KR),
                delete(ADDRESSES + "/" + othersId),
                put(ADDRESSES + "/" + othersId + "/default"))) {
            send(request)
                    .andExpect(status().isNotFound())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.code").value("ADDRESS_NOT_FOUND"));
        }

        assertThat(jdbc.queryForList("select * from member_address")).isEqualTo(addressesBefore);
        assertThat(jdbc.queryForList("select * from member where email <> 'rival@example.com' order by id"))
                .isEqualTo(membersBefore);
        assertThat(jdbc.queryForObject(
                "select default_address_id from member where email = 'rival@example.com'", Long.class)).isNull();
    }

    @Test
    void 숫자가_아닌_배송지_ID는_입력_오류다() throws Exception {
        send(delete(ADDRESSES + "/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    private ResultActions list() throws Exception {
        return mvc.perform(get(ADDRESSES).cookie(session));
    }

    private ResultActions add(String address) throws Exception {
        return send(post(ADDRESSES).content(address));
    }

    private long addedId(String address) throws Exception {
        String body = add(address).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.<Number>read(body, "$.id").longValue();
    }

    private ResultActions send(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.with(csrfCookie()).cookie(session).contentType(MediaType.APPLICATION_JSON));
    }

    private int addressCount() {
        return jdbc.queryForObject("select count(*) from member_address", Integer.class);
    }

    private Cookie login(String email) throws Exception {
        members.save(new Member(email, passwordEncoder.encode(PASSWORD), "김팬", Role.CUSTOMER));
        Cookie cookie = mvc.perform(post("/api/auth/login").with(csrfCookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s"}
                                """.formatted(email, PASSWORD)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie("SESSION");
        assertThat(cookie).isNotNull();
        return cookie;
    }

    /** 길이 제한이 있는 모든 항목을 제한보다 {@code extra}만큼 길게 만든다. */
    private static String addressOfLength(int extra) {
        return """
                {"recipient": "%s", "phone": "%s", "countryCode": "GB", "address1": "%s", "address2": "%s",
                 "city": "%s", "state": "%s", "postalCode": "%s"}
                """.formatted("가".repeat(100 + extra), "1".repeat(30 + extra), "가".repeat(255 + extra),
                "가".repeat(255 + extra), "가".repeat(100 + extra), "가".repeat(100 + extra), "1".repeat(20 + extra));
    }
}
