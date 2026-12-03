package com.minhduc.careerconnect.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = {
        "CANDIDATE_API_PARTNER_EMAIL=doitac1@example.com",
        "CANDIDATE_API_KEY_SHA256=3162cdcde17098260141e24f8bcbafa7f097085bfd1959457488bbdc6516cc35"
})
@AutoConfigureMockMvc
@Transactional
class CandidateApiIntegrationTest {

    private static final String URL = "/api/candidates";
    private static final String TEST_KEY = "case-test-placeholder";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void loginSessionDoesNotReplaceKeyAndWrongKeyIsRejected() throws Exception {
        mvc.perform(get(URL).with(user("doitac1@example.com").roles("PARTNER")))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.error").exists());
        mvc.perform(get(URL).header("X-API-Key", "incorrect"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validKeySearchesPublicProfilesUsingSharedFilters() throws Exception {
        jdbc.update("UPDATE profiles SET status = 'APPROVED', is_public = TRUE WHERE id = 1");
        mvc.perform(get(URL).header("X-API-Key", TEST_KEY).param("q", "Nguyễn Văn An")
                        .param("skill", "1", "15").param("level", "4", "3").param("sort", "COMPLETENESS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1)).andExpect(jsonPath("$.pageSize").value(10))
                .andExpect(jsonPath("$.totalItems").value(1)).andExpect(jsonPath("$.items[0].id").value(1))
                .andExpect(jsonPath("$.items[0].email").doesNotExist())
                .andExpect(jsonPath("$.items[0].phone").doesNotExist());

        jdbc.update("UPDATE profiles SET status = 'DRAFT', is_public = FALSE WHERE id = 1");
        mvc.perform(get(URL).header("X-API-Key", TEST_KEY).param("q", "Nguyễn Văn An"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void invalidFiltersReturnJsonAndLockedPartnerKeyIsRejected() throws Exception {
        mvc.perform(get(URL).header("X-API-Key", TEST_KEY).param("skill", "1").param("level", "6"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").exists());
        mvc.perform(get(URL).header("X-API-Key", TEST_KEY).param("page", "abc"))
                .andExpect(status().isBadRequest());
        jdbc.update("UPDATE users SET is_locked = TRUE WHERE email = 'doitac1@example.com'");
        mvc.perform(get(URL).header("X-API-Key", TEST_KEY)).andExpect(status().isUnauthorized());
    }

    @Test
    void swaggerUiAndSpecificationAreAvailableWithoutKey() throws Exception {
        mvc.perform(get("/api-docs/index.html")).andExpect(status().isOk());
        mvc.perform(get("/api-docs/openapi.yaml")).andExpect(status().isOk());
    }
}
