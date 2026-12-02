package com.minhduc.careerconnect.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional(isolation = Isolation.READ_COMMITTED)
class PartnerInterviewIntegrationTest {

    private static final String NEW_REQUEST = "/partner/interviews/new/{id}";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private final String marker = UUID.randomUUID().toString();
    private final String partner = marker + "-partner@example.com";
    private final String colleague = marker + "-colleague@example.com";
    private final String student = marker + "-student@example.com";
    private long profileId;

    @BeforeEach
    void createAccountsAndProfile() {
        String taxCode = marker.substring(0, 18);
        jdbc.update("INSERT INTO companies (name, tax_code) VALUES ('Interview Company', ?)", taxCode);
        for (String email : new String[] {partner, colleague}) {
            jdbc.update("""
                    INSERT INTO users (email, password_hash, full_name, role, company_id)
                    SELECT ?, 'test', 'Partner', 'PARTNER', id FROM companies WHERE tax_code = ?
                    """, email, taxCode);
        }
        jdbc.update("INSERT INTO users (email, password_hash, full_name, role) VALUES (?, 'test', 'Candidate', 'STUDENT')",
                student);
        jdbc.update("""
                INSERT INTO profiles (user_id, slug, status, is_public)
                SELECT id, ?, 'APPROVED', TRUE FROM users WHERE email = ?
                """, marker, student);
        profileId = jdbc.queryForObject("SELECT id FROM profiles WHERE slug = ?", Long.class, marker);
    }

    @Test
    void sendsAndListsOnlyRequestsOfLoggedInPartner() throws Exception {
        mvc.perform(get(NEW_REQUEST, profileId).with(user(partner).roles("PARTNER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Candidate")));
        LocalDateTime proposed = now().plusDays(1);
        mvc.perform(submit(partner, proposed)).andExpect(redirectedUrl("/partner/interviews"));
        assertEquals(proposed, jdbc.queryForObject("SELECT proposed_time FROM interview_requests WHERE profile_id = ?",
                (rs, row) -> rs.getObject(1, LocalDateTime.class), profileId));
        mvc.perform(get("/partner/interviews").with(user(partner).roles("PARTNER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Backend Developer")))
                .andExpect(content().string(containsString("Interview note")))
                .andExpect(content().string(containsString("Đang xử lý")));
        mvc.perform(get("/partner/interviews").with(user(colleague).roles("PARTNER")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Interview note"))));
    }

    @Test
    void sameCompanyCannotSendAgainWhilePendingButCanAfterDeclined() throws Exception {
        mvc.perform(submit(partner, now().plusDays(1))).andExpect(redirectedUrl("/partner/interviews"));
        mvc.perform(submit(colleague, now().plusDays(2)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("errorMessage", "Công ty đã có yêu cầu đang xử lý cho ứng viên này."));
        assertEquals(1L, requestCount());

        jdbc.update("UPDATE interview_requests SET status = 'DECLINED' WHERE profile_id = ?", profileId);
        mvc.perform(submit(colleague, now().plusDays(2))).andExpect(redirectedUrl("/partner/interviews"));
        assertEquals(2L, requestCount());
    }

    @Test
    void rejectsPastTimeMissingFieldsAndPrivateProfile() throws Exception {
        mvc.perform(submit(partner, now().minusMinutes(1)))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("errorMessage"));
        mvc.perform(post(NEW_REQUEST, profileId).with(user(partner).roles("PARTNER")).with(csrf()))
                .andExpect(model().attributeHasFieldErrors("form", "position", "mode", "proposedTime"));
        mvc.perform(get("/partner/interviews").with(user(student).roles("STUDENT")))
                .andExpect(status().isForbidden());

        jdbc.update("UPDATE profiles SET status = 'DRAFT', is_public = FALSE WHERE id = ?", profileId);
        mvc.perform(submit(partner, now().plusDays(1))).andExpect(status().isNotFound());
        assertEquals(0L, requestCount());
    }

    private MockHttpServletRequestBuilder submit(String email, LocalDateTime proposed) {
        return post(NEW_REQUEST, profileId).with(user(email).roles("PARTNER")).with(csrf())
                .param("position", "Backend Developer").param("mode", "ONLINE")
                .param("proposedTime", proposed.toString()).param("note", "Interview note");
    }

    private long requestCount() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM interview_requests WHERE profile_id = ?", Long.class, profileId);
    }

    private static LocalDateTime now() {
        return LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh")).truncatedTo(ChronoUnit.MINUTES);
    }
}
