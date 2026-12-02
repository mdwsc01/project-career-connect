package com.minhduc.careerconnect.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecurityChecklistIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private final String marker = UUID.randomUUID().toString();
    private final String owner = marker + "-owner@example.com";
    private final String other = marker + "-other@example.com";
    private final String partner = marker + "-partner@example.com";
    private long profileId;
    private long projectId;

    @BeforeEach
    void prepareAccounts() {
        jdbc.update("""
                INSERT INTO users (email, password_hash, full_name, role)
                VALUES (?, 'test', 'Candidate owner', 'STUDENT'), (?, 'test', 'Other student', 'STUDENT'),
                       (?, 'test', 'Test partner', 'PARTNER')
                """, owner, other, partner);
        jdbc.update("""
                INSERT INTO profiles (user_id, slug, status, is_public, phone, summary)
                SELECT id, ?, 'APPROVED', TRUE, '0901234567', '<strong>MARKUP_TEST</strong>'
                FROM users WHERE email = ?
                """, marker, owner);
        profileId = jdbc.queryForObject("SELECT id FROM profiles WHERE slug = ?", Long.class, marker);
        jdbc.update("""
                INSERT INTO projects (profile_id, name, role, tech_stack, github_url)
                VALUES (?, 'Owner project', 'Developer', 'Java', 'https://github.com/example/test')
                """, profileId);
        projectId = jdbc.queryForObject("SELECT id FROM projects WHERE profile_id = ?", Long.class, profileId);
    }

    @Test
    void studentCannotReadOrDeleteAnotherStudentsProject() throws Exception {
        mvc.perform(get("/me/projects/{id}/edit", projectId).with(user(other).roles("STUDENT")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/me/projects/{id}/delete", projectId).with(user(other).roles("STUDENT")).with(csrf()))
                .andExpect(status().isForbidden());
        assertProjectRemains();
    }

    @Test
    void ownerCannotDeleteWithoutCsrfToken() throws Exception {
        mvc.perform(post("/me/projects/{id}/delete", projectId).with(user(owner).roles("STUDENT")))
                .andExpect(status().isForbidden());
        assertProjectRemains();
    }

    @Test
    void harmlessTextWithPdfNameAndMimeFailsUploadValidation() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "test.pdf", "application/pdf",
                "Harmless test document".getBytes(StandardCharsets.UTF_8));

        mvc.perform(multipart("/me/certificates/new").file(file).with(user(owner).roles("STUDENT")).with(csrf())
                        .param("name", "Test").param("issuer", "Example").param("issuedDate", "2020-01-01"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("fileError", "Nội dung file không phải PDF/JPG/PNG hợp lệ"));
        assertEquals(0L, jdbc.queryForObject("SELECT COUNT(*) FROM certificates WHERE profile_id = ?",
                Long.class, profileId));
    }

    @Test
    void publicProfileOmitsStructuredContactFields() throws Exception {
        mvc.perform(get("/partner/candidates/{id}", profileId).with(user(partner).roles("PARTNER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Candidate owner")))
                .andExpect(content().string(not(containsString(owner))))
                .andExpect(content().string(not(containsString("0901234567"))));
    }

    @Test
    void userMarkupAppearsAsTextInProfile() throws Exception {
        mvc.perform(get("/partner/candidates/{id}", profileId).with(user(partner).roles("PARTNER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("&lt;strong&gt;MARKUP_TEST&lt;/strong&gt;")))
                .andExpect(content().string(not(containsString("<strong>MARKUP_TEST</strong>"))));
    }

    @Test
    void privateAvatarIsVisibleToOwnerAndAdminOnly() throws Exception {
        byte[] png = Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+X2ZkAAAAASUVORK5CYII=");
        var ownerUser = user(owner).roles("STUDENT");
        try {
            mvc.perform(multipart("/me/avatar")
                            .file(new MockMultipartFile("file", "avatar.png", "image/png", png))
                            .with(ownerUser).with(csrf()))
                    .andExpect(status().is3xxRedirection());
            mvc.perform(get("/files/avatars/{id}", profileId).with(user(partner).roles("PARTNER")))
                    .andExpect(status().isOk());
            jdbc.update("UPDATE profiles SET status = 'DRAFT', is_public = FALSE WHERE id = ?", profileId);
            mvc.perform(get("/files/avatars/{id}", profileId).with(user(partner).roles("PARTNER")))
                    .andExpect(status().isNotFound());
            mvc.perform(get("/files/avatars/{id}", profileId).with(user(other).roles("STUDENT")))
                    .andExpect(status().isNotFound());
            mvc.perform(get("/files/avatars/{id}", profileId).with(ownerUser))
                    .andExpect(status().isOk()).andExpect(content().bytes(png));
            mvc.perform(get("/files/avatars/{id}", profileId).with(user("admin@example.com").roles("ADMIN")))
                    .andExpect(status().isOk()).andExpect(content().bytes(png));
        } finally {
            mvc.perform(post("/me/avatar/delete").with(ownerUser).with(csrf()));
        }
    }

    private void assertProjectRemains() {
        assertEquals("Owner project", jdbc.queryForObject("SELECT name FROM projects WHERE id = ?",
                String.class, projectId));
    }
}
