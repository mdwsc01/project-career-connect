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

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.minhduc.careerconnect.service.AdminProfileReviewService;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class NotificationIntegrationTest {

    @Test
    void openingTheSameNotificationTwiceKeepsUnreadCountStable() throws Exception {
        String email = createStudent();
        insertNotice(email, "/me/profile");
        insertNotice(email, "/me/profile");
        long id = noticeId(email);
        var owner = user(email).roles("STUDENT");

        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/notifications/{id}/read", id).with(owner).with(csrf()))
                    .andExpect(redirectedUrl("/me/profile"));
            assertEquals(1, unread(email));
        }
    }

    @Test
    void notificationWithoutLinkReturnsToListAndMarksRead() throws Exception {
        String email = createStudent();
        insertNotice(email, null);

        mvc.perform(post("/notifications/{id}/read", noticeId(email)).with(user(email).roles("STUDENT"))
                        .with(csrf()))
                .andExpect(redirectedUrl("/notifications"));
        assertEquals(0, unread(email));
    }

    @Test
    void secondPageKeepsUnreadCountAcrossPages() throws Exception {
        String email = createStudent();
        for (int i = 0; i < 21; i++) {
            insertNotice(email, "/me/profile");
        }
        long newest = noticeId(email);

        mvc.perform(get("/notifications").param("page", "2").with(user(email).roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(model().attribute("unreadNotificationCount", 21L))
                .andExpect(content().string(containsString("Trang 2/2")))
                .andExpect(content().string(not(containsString("/notifications/" + newest + "/read"))));
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private AdminProfileReviewService review;

    @Test
    void profileReviewsNotifyOnlyTheirOwnersAndOpenProfile() throws Exception {
        String approved = createStudent();
        String rejected = createStudent();
        review.approve(createPendingProfile(approved), "admin@careerconnect.example.com");
        review.reject(createPendingProfile(rejected), "admin@careerconnect.example.com", "Bổ sung dự án");
        var owner = user(approved).roles("STUDENT");

        mvc.perform(get("/notifications").with(owner))
                .andExpect(status().isOk())
                .andExpect(model().attribute("unreadNotificationCount", 1L))
                .andExpect(content().string(containsString("Hồ sơ đã được duyệt")))
                .andExpect(content().string(not(containsString("Hồ sơ bị từ chối"))));
        mvc.perform(post("/notifications/{id}/read", noticeId(approved)).with(owner).with(csrf()))
                .andExpect(redirectedUrl("/me/profile"));
        mvc.perform(get("/notifications").with(owner))
                .andExpect(model().attribute("unreadNotificationCount", 0L));
        assertEquals(1, unread(rejected));
    }

    @Test
    void readActionsAreScopedAndUnsupportedLinksReturnToList() throws Exception {
        String first = createStudent();
        String second = createStudent();
        insertNotice(first, "/me/profile");
        insertNotice(first, "https://example.com");
        insertNotice(second, "/me/profile");
        var owner = user(first).roles("STUDENT");

        mvc.perform(post("/notifications/{id}/read", noticeId(second)).with(owner).with(csrf()))
                .andExpect(status().isNotFound());
        mvc.perform(post("/notifications/read-all").with(owner)).andExpect(status().isForbidden());
        mvc.perform(post("/notifications/{id}/read", noticeId(first)).with(owner).with(csrf()))
                .andExpect(redirectedUrl("/notifications"));
        assertEquals(1, unread(first));
        mvc.perform(post("/notifications/read-all").with(owner).with(csrf()))
                .andExpect(redirectedUrl("/notifications"));
        assertEquals(0, unread(first));
        assertEquals(1, unread(second));
    }

    private String createStudent() {
        String email = UUID.randomUUID() + "@example.com";
        jdbc.update("""
                INSERT INTO users (email, password_hash, full_name, role)
                VALUES (?, 'test', 'Candidate', 'STUDENT')
                """, email);
        return email;
    }

    private long createPendingProfile(String email) {
        jdbc.update("""
                INSERT INTO profiles (user_id, slug, status)
                SELECT id, ?, 'PENDING' FROM users WHERE email = ?
                """, email, email);
        return jdbc.queryForObject("SELECT id FROM profiles WHERE slug = ?", Long.class, email);
    }

    private void insertNotice(String email, String link) {
        jdbc.update("""
                INSERT INTO notifications (user_id, type, title, link_url)
                SELECT id, 'TEST', 'Test notice', ? FROM users WHERE email = ?
                """, link, email);
    }

    private long noticeId(String email) {
        return jdbc.queryForObject("""
                SELECT MAX(n.id) FROM notifications n JOIN users u ON u.id = n.user_id WHERE u.email = ?
                """, Long.class, email);
    }

    private long unread(String email) {
        return jdbc.queryForObject("""
                SELECT COUNT(*) FROM notifications n JOIN users u ON u.id = n.user_id
                WHERE u.email = ? AND n.is_read = FALSE
                """, Long.class, email);
    }
}
