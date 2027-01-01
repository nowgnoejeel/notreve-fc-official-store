package com.notrevefc.store.catalog;

import static com.notrevefc.store.CsrfCookie.csrfCookie;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import com.jayway.jsonpath.JsonPath;
import com.notrevefc.store.Concurrently;
import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.StoreTables;
import com.notrevefc.store.TestCatalog;
import com.notrevefc.store.TestLogin;
import com.notrevefc.store.TestLogin.Session;
import com.notrevefc.store.catalog.application.ProductAdminService;
import com.notrevefc.store.catalog.domain.ProductDetails;
import com.notrevefc.store.catalog.domain.ProductStatus;
import com.notrevefc.store.catalog.domain.Size;
import com.notrevefc.store.member.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@IntegrationTest
class CategoryAdminTest {

    private static final String CATEGORIES = "/api/admin/categories";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    TestLogin testLogin;

    @Autowired
    TestCatalog testCatalog;

    @Autowired
    ProductAdminService productAdminService;

    private Session session;

    @BeforeEach
    void 카테고리를_되돌리고_관리자로_로그인한다() throws Exception {
        StoreTables.clear(jdbc);
        session = testLogin.loginOnly(Role.ADMIN);
    }

    @Test
    void 처음에는_정해진_카테고리_26개가_있다() throws Exception {
        list().andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(26))
                .andExpect(names("KITS", "Shirts", "Shorts", "Socks"))
                .andExpect(names("TRAINING", "Tops", "Jackets", "Trousers & Shorts"))
                .andExpect(names("CLOTHING", "T-Shirts", "Polo Shirts", "Hoodies & Sweatshirts", "Jackets & Coats",
                        "Tracksuits", "Trousers & Shorts", "Nightwear & Underwear"))
                .andExpect(names("RETRO", "Shirts", "Clothing"))
                .andExpect(names("ACCESSORIES", "Headwear", "Scarves & Gloves", "Bags & Wallets",
                        "Jewellery & Watches", "Mugs & Glassware", "Home & Office", "Toys & Games", "Souvenirs",
                        "Collectibles & Memorabilia", "Footballs & Equipment", "Pet Accessories"))
                .andExpect(jsonPath("$[?(@.productType == 'KIT_SHIRT')].id").value(contains(1)))
                .andExpect(jsonPath("$[?(@.productType == 'KIT_OTHER')].id").value(contains(2, 3)))
                .andExpect(jsonPath("$[?(@.productType == 'GENERAL')]").value(hasSize(23)));
    }

    /** 묶음도 정한 순서로 나와야 하므로 전체 목록의 순서를 본다. */
    @Test
    void 묶음_순서로_보여준다() throws Exception {
        List<String> groups = JsonPath.read(list().andReturn().getResponse().getContentAsString(), "$[*].group");

        assertThat(groups.stream().distinct()).containsExactly("KITS", "TRAINING", "CLOTHING", "RETRO", "ACCESSORIES");
        assertThat(groups).isSortedAccordingTo((left, right) -> Integer.compare(
                groups.indexOf(left), groups.indexOf(right)));
    }

    @Test
    void 카테고리를_관리한다() throws Exception {
        add("KITS", " Gloves ", "KIT_OTHER").andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.group").value("KITS"))
                .andExpect(jsonPath("$.name").value("Gloves"))
                .andExpect(jsonPath("$.productType").value("KIT_OTHER"));
        long added = addedId("KITS", "Bibs");
        list().andExpect(names("KITS", "Shirts", "Shorts", "Socks", "Gloves", "Bibs"));

        change(added, "KITS", "Training Bibs").andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Training Bibs"));
        list().andExpect(names("KITS", "Shirts", "Shorts", "Socks", "Gloves", "Training Bibs"));

        remove(added).andExpect(status().isNoContent());
        list().andExpect(names("KITS", "Shirts", "Shorts", "Socks", "Gloves"));
        for (ResultActions result : List.of(remove(added), change(added, "KITS", "Bibs"))) {
            result.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));
        }
    }

    /** 순서 번호를 그대로 들고 가면 새 묶음의 중간에 끼어든다. */
    @Test
    void 다른_묶음으로_옮기면_맨_뒤에_놓는다() throws Exception {
        long moved = addedId("KITS", "Gloves");
        changeOrder("KITS", moved, 1, 2, 3).andExpect(status().isNoContent());

        change(moved, "RETRO", "Gloves").andExpect(status().isOk())
                .andExpect(jsonPath("$.group").value("RETRO"))
                .andExpect(jsonPath("$.productType").value("GENERAL"));

        list().andExpect(names("RETRO", "Shirts", "Clothing", "Gloves"))
                .andExpect(names("KITS", "Shirts", "Shorts", "Socks"));
    }

    @Test
    void 같은_묶음에서는_이름이_겹칠_수_없다() throws Exception {
        long clothingShirts = addedId("CLOTHING", "Shirts");

        for (ResultActions result : List.of(add("KITS", "Shirts", "GENERAL"), add("KITS", "shirts", "GENERAL"),
                change(clothingShirts, "KITS", "Shirts"), change(clothingShirts, "CLOTHING", "Tracksuits"))) {
            result.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CATEGORY_NAME_DUPLICATED"));
        }
        list().andExpect(jsonPath("$[?(@.group == 'CLOTHING')].name").value(hasItem("Shirts")))
                .andExpect(names("KITS", "Shirts", "Shorts", "Socks"));
    }

    @Test
    void 묶음_안의_순서를_바꾼다() throws Exception {
        changeOrder("KITS", 3, 1, 2).andExpect(status().isNoContent());

        list().andExpect(names("KITS", "Socks", "Shirts", "Shorts"))
                .andExpect(names("TRAINING", "Tops", "Jackets", "Trousers & Shorts"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1,2", "1,2,2", "1,2,4", "1,2,3,3", "1,2,3,4", ""})
    void 순서에는_묶음의_모든_카테고리가_한_번씩_있어야_한다(String ids) throws Exception {
        send(put(CATEGORIES + "/order"), """
                {"group": "KITS", "categoryIds": [%s]}
                """.formatted(ids)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CATEGORY_ORDER_INVALID"));

        list().andExpect(names("KITS", "Shirts", "Shorts", "Socks"));
    }

    @ParameterizedTest
    @CsvSource({"{}, group|name|productType",
            "'{\"group\": \"KITS\", \"name\": \" \", \"productType\": \"GENERAL\"}', name",
            "'{\"group\": \"KITS\", \"name\": \"Gloves\"}', productType"})
    void 잘못된_입력은_항목별로_알려준다(String body, String fields) throws Exception {
        send(post(CATEGORIES), body).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors[*].field").value(containsInAnyOrder(fields.split("\\|"))));
    }

    @Test
    void 이름은_50자까지고_정해진_묶음만_쓴다() throws Exception {
        add("KITS", "a".repeat(50), "GENERAL").andExpect(status().isCreated());
        add("KITS", "b".repeat(51), "GENERAL").andExpect(status().isBadRequest());
        add("MEN", "Shirts", "GENERAL").andExpect(status().isBadRequest());
        send(put(CATEGORIES + "/order"), "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(2));
    }

    @Test
    void 같은_카테고리를_동시에_추가하면_한_건만_성공한다() throws Exception {
        List<Integer> statuses = Concurrently.send(5, () -> add("KITS", "Gloves", "KIT_OTHER"));

        assertThat(Collections.frequency(statuses, 201)).isEqualTo(1);
        assertThat(Collections.frequency(statuses, 409)).isEqualTo(4);
    }

    /** 차례로 처리하지 않으면 맨 뒤의 순서 번호가 겹친다. */
    @Test
    void 동시에_추가해도_순서가_겹치지_않는다() throws Exception {
        List<Integer> statuses = Concurrently.send(5, number -> add("KITS", "Item " + number, "GENERAL")).stream()
                .map(response -> response.getStatus()).toList();

        assertThat(statuses).containsOnly(201);
        assertThat(jdbc.queryForList("select sort_order from category where category_group = 'KITS'", Integer.class))
                .hasSize(8).doesNotHaveDuplicates();
    }

    @Test
    void 고객은_카테고리를_관리할_수_없다() throws Exception {
        session = testLogin.loginOnly(Role.CUSTOMER);

        list().andExpect(status().isForbidden());
        add("KITS", "Gloves", "KIT_OTHER").andExpect(status().isForbidden());
    }

    @Test
    void 상품이_있는_카테고리는_삭제할_수_없다() throws Exception {
        long category = addedId("ACCESSORIES", "Umbrellas");
        long draft = productAdminService.create(product(category), Set.of(Size.ONE_SIZE));
        remove(category).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CATEGORY_IN_USE"));

        long stopped = testCatalog.onSale(product(category), Size.ONE_SIZE);
        productAdminService.change(draft, product(TestCatalog.HEADWEAR));
        remove(category).andExpect(status().isConflict());
        productAdminService.changeStatus(stopped, ProductStatus.STOPPED);
        remove(category).andExpect(status().isConflict());

        productAdminService.change(stopped, product(TestCatalog.HEADWEAR));
        remove(category).andExpect(status().isNoContent());
    }

    @Test
    void 삭제와_상품_등록이_겹쳐도_하나만_성공한다() throws Exception {
        for (int i = 0; i < 10; i++) {
            long category = addedId("ACCESSORIES", "Umbrellas " + i);

            List<Integer> statuses = Concurrently.send(2,
                    number -> number == 0 ? createProduct(category) : remove(category)).stream()
                    .map(response -> response.getStatus()).toList();

            // 등록이 먼저면 삭제가 409, 삭제가 먼저면 등록이 404다.
            assertThat(statuses).isIn(List.of(201, 409), List.of(404, 204));
        }
    }

    @Test
    void 삭제와_상품의_카테고리_변경이_겹쳐도_하나만_성공한다() throws Exception {
        long productId = productAdminService.create(product(TestCatalog.HEADWEAR), Set.of(Size.ONE_SIZE));
        for (int i = 0; i < 10; i++) {
            long category = addedId("ACCESSORIES", "Umbrellas " + i);

            List<Integer> statuses = Concurrently.send(2,
                    number -> number == 0 ? moveProduct(productId, category) : remove(category)).stream()
                    .map(response -> response.getStatus()).toList();

            // 변경이 먼저면 삭제가 409, 삭제가 먼저면 변경이 404다.
            assertThat(statuses).isIn(List.of(200, 409), List.of(404, 204));
        }
    }

    private static ProductDetails product(long categoryId) {
        return new ProductDetails("우산", "설명", 1500, null, categoryId, null, false, null, null, null);
    }

    private ResultActions createProduct(long categoryId) throws Exception {
        return send(post("/api/admin/products"), """
                {"name": "우산", "description": "설명", "price": 1500, "categoryId": %d, "clearance": false,
                 "sizes": ["ONE_SIZE"]}
                """.formatted(categoryId));
    }

    private ResultActions moveProduct(long productId, long categoryId) throws Exception {
        return send(put("/api/admin/products/" + productId), """
                {"name": "우산", "description": "설명", "price": 1500, "categoryId": %d, "clearance": false}
                """.formatted(categoryId));
    }

    private static ResultMatcher names(String group, String... names) {
        return jsonPath("$[?(@.group == '" + group + "')].name").value(contains(names));
    }

    private ResultActions list() throws Exception {
        return mvc.perform(get(CATEGORIES).cookie(session.cookie()));
    }

    private ResultActions add(String group, String name, String productType) throws Exception {
        return send(post(CATEGORIES), """
                {"group": "%s", "name": "%s", "productType": "%s"}
                """.formatted(group, name, productType));
    }

    private long addedId(String group, String name) throws Exception {
        ResultActions result = add(group, name, "GENERAL").andExpect(status().isCreated());
        return JsonPath.<Number>read(result.andReturn().getResponse().getContentAsString(), "$.id").longValue();
    }

    private ResultActions change(long id, String group, String name) throws Exception {
        return send(put(CATEGORIES + "/" + id), """
                {"group": "%s", "name": "%s"}
                """.formatted(group, name));
    }

    private ResultActions changeOrder(String group, long... ids) throws Exception {
        return send(put(CATEGORIES + "/order"), """
                {"group": "%s", "categoryIds": %s}
                """.formatted(group, Arrays.toString(ids)));
    }

    private ResultActions remove(long id) throws Exception {
        return mvc.perform(delete(CATEGORIES + "/" + id).with(csrfCookie()).cookie(session.cookie()));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(request.with(csrfCookie()).cookie(session.cookie())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
