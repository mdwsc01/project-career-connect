package com.minhduc.careerconnect.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.minhduc.careerconnect.repository.ShortlistRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ShortlistIntegrationTest {

    @Test
    void noteAtMaximumLengthIsSavedFromForm() throws Exception {
        long id = profile(1, "APPROVED", true);
        String note = "a".repeat(500);

        mvc.perform(post("/partner/shortlist/{id}/add", id).with(user(partner).roles("PARTNER")).with(csrf())
                        .param("note", note))
                .andExpect(flash().attributeExists("successMessage"));
        assertEquals(note, shortlist.findPage(partner, 1).getContent().get(0).note());
    }

    @Test
    void oversizedNoteDoesNotOverwriteSavedNote() throws Exception {
        long id = profile(1, "APPROVED", true);
        shortlist.add(partner, id, "Saved note");

        mvc.perform(post("/partner/shortlist/{id}/note", id).with(user(partner).roles("PARTNER")).with(csrf())
                        .param("note", "a".repeat(501)))
                .andExpect(flash().attributeExists("errorMessage"));
        assertEquals("Saved note", shortlist.findPage(partner, 1).getContent().get(0).note());
    }

    @Test
    void studentCannotAddCandidateEvenWithCsrfToken() throws Exception {
        long id = profile(1, "APPROVED", true);

        mvc.perform(post("/partner/shortlist/{id}/add", id).with(user("student@example.com").roles("STUDENT"))
                        .with(csrf()))
                .andExpect(status().isForbidden());
        assertEquals(0L, jdbc.queryForObject("SELECT COUNT(*) FROM shortlists WHERE profile_id = ?", Long.class, id));
    }

    @Test
    void removingCandidateWithoutCsrfDoesNotChangeShortlist() throws Exception {
        long id = profile(1, "APPROVED", true);
        shortlist.add(partner, id, "");

        mvc.perform(post("/partner/shortlist/{id}/remove", id).with(user(partner).roles("PARTNER")))
                .andExpect(status().isForbidden());
        assertEquals(1, shortlist.findPage(partner, 1).getTotalElements());
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ShortlistRepository shortlist;

    private final String marker = UUID.randomUUID().toString();
    private final String partner = marker + "-partner@example.com";
    private final String other = marker + "-other@example.com";

    @BeforeEach
    void createCompaniesAndPartners() {
        createPartner(partner, marker.substring(0, 18) + "1");
        createPartner(other, marker.substring(0, 18) + "2");
    }

    @Test
    void duplicateKeepsOriginalNoteAndActionsAreScopedToCompany() throws Exception {
        long id = profile(1, "APPROVED", true);
        String returnTo = "/partner/candidates?q=Java%20%2B%20SQL&skill=2&skill=3";
        mvc.perform(post("/partner/shortlist/{id}/add", id).with(user(partner).roles("PARTNER")).with(csrf())
                        .param("note", "Original note").param("returnTo", returnTo))
                .andExpect(redirectedUrl(returnTo))
                .andExpect(flash().attributeExists("successMessage"));
        mvc.perform(post("/partner/shortlist/{id}/add", id).with(user(partner).roles("PARTNER")).with(csrf())
                        .param("note", "Duplicate note"))
                .andExpect(flash().attributeExists("infoMessage"));
        mvc.perform(post("/partner/shortlist/{id}/note", id).with(user(other).roles("PARTNER")).with(csrf())
                        .param("note", "Other company"))
                .andExpect(flash().attributeExists("errorMessage"));
        mvc.perform(post("/partner/shortlist/{id}/remove", id).with(user(other).roles("PARTNER")).with(csrf()))
                .andExpect(flash().attributeExists("infoMessage"));

        assertEquals(1, shortlist.findPage(partner, 1).getTotalElements());
        assertEquals(0, shortlist.findPage(other, 1).getTotalElements());
        mvc.perform(get("/partner/shortlist").with(user(partner).roles("PARTNER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Original note")));
        mvc.perform(get("/partner/candidates/{id}", id).with(user(partner).roles("PARTNER")))
                .andExpect(content().string(containsString("/partner/shortlist/" + id + "/remove")));

        mvc.perform(post("/partner/shortlist/{id}/note", id).with(user(partner).roles("PARTNER")).with(csrf())
                        .param("note", "Edited note"))
                .andExpect(flash().attributeExists("successMessage"));
        assertEquals("Edited note", shortlist.findPage(partner, 1).getContent().get(0).note());
        mvc.perform(post("/partner/shortlist/{id}/remove", id).with(user(partner).roles("PARTNER")).with(csrf()))
                .andExpect(flash().attributeExists("successMessage"));
        assertEquals(0, shortlist.findPage(partner, 1).getTotalElements());
    }

    @Test
    void paginationRetainsWithdrawnEntryWithoutExposingProfile() throws Exception {
        long oldest = profile(1, "APPROVED", true);
        assertEquals(1, shortlist.add(partner, oldest, "Private company note"));
        for (int i = 2; i <= 11; i++) {
            assertEquals(1, shortlist.add(partner, profile(i, "APPROVED", true), ""));
        }
        jdbc.update("UPDATE profiles SET status = 'DRAFT', is_public = FALSE WHERE id = ?", oldest);
        assertEquals(0, shortlist.add(other, oldest, ""));

        mvc.perform(get("/partner/shortlist").param("page", "2").with(user(partner).roles("PARTNER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Trang 2/2")))
                .andExpect(content().string(containsString("Private company note")))
                .andExpect(content().string(not(containsString("Candidate 1"))))
                .andExpect(content().string(not(containsString("/partner/candidates/" + oldest))));
    }

    private void createPartner(String email, String taxCode) {
        jdbc.update("INSERT INTO companies (name, tax_code) VALUES ('Shortlist Company', ?)", taxCode);
        jdbc.update("""
                INSERT INTO users (email, password_hash, full_name, role, company_id)
                SELECT ?, 'test', 'Partner', 'PARTNER', id FROM companies WHERE tax_code = ?
                """, email, taxCode);
    }

    private long profile(int number, String status, boolean visibility) {
        String slug = marker + "-" + number;
        String email = slug + "@example.com";
        jdbc.update("INSERT INTO users (email, password_hash, full_name, role) VALUES (?, 'test', ?, 'STUDENT')",
                email, "Candidate " + number);
        jdbc.update("""
                INSERT INTO profiles (user_id, slug, status, is_public)
                SELECT id, ?, ?, ? FROM users WHERE email = ?
                """, slug, status, visibility, email);
        return jdbc.queryForObject("SELECT id FROM profiles WHERE slug = ?", Long.class, slug);
    }
}
