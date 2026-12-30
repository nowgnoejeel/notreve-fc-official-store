package com.notrevefc.store;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

class ApiDocsTest {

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
