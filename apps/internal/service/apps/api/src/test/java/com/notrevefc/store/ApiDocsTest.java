package com.notrevefc.store;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

class ApiDocsTest {

    /** 이름이 같으면 API 문서에서 한 타입이 다른 타입을 덮어쓴다. */
    @Test
    void 요청과_응답_타입의_이름이_겹치지_않는다() throws IOException {
        List<String> names = Arrays.stream(new PathMatchingResourcePatternResolver()
                        .getResources("classpath*:com/notrevefc/store/*/web/*.class"))
                .map(resource -> resource.getFilename().replaceAll(".*\\$|\\.class$", ""))
                .filter(name -> name.endsWith("Request") || name.endsWith("Response"))
                .toList();

        assertThat(names).contains("OrderRequest", "OrderResponse").doesNotHaveDuplicates();
    }

    @Nested
    @IntegrationTest
    @ActiveProfiles("local")
    class 로컬_프로필 {

        @Autowired
        MockMvc mvc;

        @Test
        void API_문서에_회원_API가_있다() throws Exception {
            mvc.perform(get("/v3/api-docs"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.paths['/api/members'].post").exists())
                    .andExpect(jsonPath("$.info.description").value(containsString("/api/auth/logout")));
        }

        @Test
        void 로그인한_회원은_입력값으로_나오지_않는다() throws Exception {
            mvc.perform(get("/v3/api-docs"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.paths['/api/members/me'].get").exists())
                    .andExpect(jsonPath("$.paths['/api/members/me'].get.parameters").doesNotExist());
        }

        @Test
        void 응답의_모든_필드는_필수다() throws Exception {
            mvc.perform(get("/v3/api-docs"))
                    .andExpect(jsonPath("$.components.schemas.ListedProductResponse.required",
                            containsInAnyOrder("id", "name", "price", "salePrice", "imageUrl", "soldOut")))
                    // 이름이 Response로 끝나지 않아도 응답이 참조하면 응답이다.
                    .andExpect(jsonPath("$.components.schemas.AddressDetails.required",
                            containsInAnyOrder("recipient", "phone", "countryCode", "address1", "address2", "city",
                                    "state", "postalCode")));
        }

        @Test
        void 값이_없을_수_있는_필드는_null을_허용한다() throws Exception {
            mvc.perform(get("/v3/api-docs"))
                    .andExpect(jsonPath("$.components.schemas.ListedProductResponse.properties.salePrice.type",
                            containsInAnyOrder("integer", "null")))
                    .andExpect(jsonPath("$.components.schemas.ListedProductResponse.properties.price.type")
                            .value("integer"))
                    .andExpect(jsonPath("$.components.schemas.ProductResponse.properties.marking.oneOf[*]['$ref']",
                            contains("#/components/schemas/MarkingOptionResponse")))
                    .andExpect(jsonPath("$.components.schemas.ProductResponse.properties.marking.oneOf[*].type",
                            contains("null")));
        }

        @Test
        void 요청의_선택_필드는_필수가_아니다() throws Exception {
            mvc.perform(get("/v3/api-docs"))
                    .andExpect(jsonPath("$.components.schemas.CartItemAddRequest.required",
                            containsInAnyOrder("variantId", "quantity")));
        }

        @Test
        void 문서_화면이_열린다() throws Exception {
            mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        }
    }

    @Nested
    @IntegrationTest
    class 기본_프로필 {

        @Autowired
        MockMvc mvc;

        @Test
        void 기본_프로필에서는_API_문서를_열지_않는다() throws Exception {
            mvc.perform(get("/v3/api-docs")).andExpect(status().isNotFound());
            mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isNotFound());
        }
    }
}
