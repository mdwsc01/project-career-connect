package com.minhduc.careerconnect.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.minhduc.careerconnect.repository.ProfileViewRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProfilePreviewIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ProfileViewRepository views;

    private final String marker = "t4e7977-" + UUID.randomUUID();
    private final String student = marker + "-student@example.com";
    private final String partner = marker + "-partner@example.com";

    @Test
    void partnerVisitsHideContactAndIncreaseStudentCounter() throws Exception {
        long id = createProfile("APPROVED", true);
        for (int i = 0; i < 2; i++) {
            mvc.perform(get("/partner/candidates/{id}", id).with(user(partner).roles("PARTNER")))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Ung vien T4E7977")))
                    .andExpect(content().string(not(containsString(student))))
                    .andExpect(content().string(not(containsString("0912345678"))));
        }

        assertEquals(2, jdbc.queryForObject("""
                SELECT COUNT(*) FROM profile_views v JOIN users u ON v.viewer_user_id = u.id
                WHERE v.profile_id = ? AND u.email = ? AND v.viewed_at IS NOT NULL
                """, Long.class, id, partner));

        mvc.perform(get("/me/profile").with(user(student).roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(model().attribute("partnerViewCount", 2L));
    }

    @Test
    void withdrawnProfileReturns404AndOwnerPreviewDoesNotCount() throws Exception {
        long id = createProfile("DRAFT", false);
        mvc.perform(get("/partner/candidates/{id}", id).with(user(partner).roles("PARTNER")))
                .andExpect(status().isNotFound());
        mvc.perform(get("/partner/candidates/{id}", id).with(user(student).roles("STUDENT")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/me/profile/preview").with(user(student).roles("STUDENT")))
                .andExpect(status().isOk());

        assertEquals(0, views.countByProfileId(id));
    }

    private long createProfile(String status, boolean isPublic) {
        jdbc.update("""
                INSERT INTO users (email, full_name, password_hash, role)
                VALUES (?, 'Ung vien T4E7977', 'test', 'STUDENT'), (?, 'Doi tac T4E7977', 'test', 'PARTNER')
                """, student, partner);
        jdbc.update("""
                INSERT INTO profiles (user_id, slug, phone, status, is_public)
                SELECT id, ?, '0912345678', ?, ? FROM users WHERE email = ?
                """, marker, status, isPublic, student);
        return jdbc.queryForObject("SELECT id FROM profiles WHERE slug = ?", Long.class, marker);
    }
}
