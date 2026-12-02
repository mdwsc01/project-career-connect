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

    @Test
    void cancellationBeforeForwardHidesInvitationAndDisallowsForward() throws Exception {
        mvc.perform(submit(partner, now().plusDays(1))).andExpect(redirectedUrl("/partner/interviews"));
        long id = requestId();
        var admin = user("admin@example.com").roles("ADMIN");

        mvc.perform(post("/admin/interviews/{id}/cancel", id).with(admin).with(csrf()))
                .andExpect(flash().attributeExists("successMessage"));
        mvc.perform(post("/admin/interviews/{id}/forward", id).with(admin).with(csrf()))
                .andExpect(flash().attributeExists("errorMessage"));
        mvc.perform(get("/me/interviews").with(user(student).roles("STUDENT")))
                .andExpect(content().string(not(containsString("Backend Developer"))));
        assertEquals("CANCELLED", requestStatus(id));
    }

    @Test
    void ownerCannotAcceptCancelledInvitation() throws Exception {
        mvc.perform(submit(partner, now().plusDays(1))).andExpect(redirectedUrl("/partner/interviews"));
        long id = requestId();
        var admin = user("admin@example.com").roles("ADMIN");
        mvc.perform(post("/admin/interviews/{id}/forward", id).with(admin).with(csrf()))
                .andExpect(flash().attributeExists("successMessage"));
        mvc.perform(post("/admin/interviews/{id}/cancel", id).with(admin).with(csrf()))
                .andExpect(flash().attributeExists("successMessage"));

        mvc.perform(post("/me/interviews/{id}/accept", id).with(user(student).roles("STUDENT")).with(csrf()))
                .andExpect(flash().attributeExists("errorMessage"));
        assertEquals("CANCELLED", requestStatus(id));
        assertEquals(0, noticeCount(partner, "INTERVIEW_ANSWERED"));
    }

    @Test
    void studentCannotCancelAnInterview() throws Exception {
        mvc.perform(submit(partner, now().plusDays(1))).andExpect(redirectedUrl("/partner/interviews"));
        long id = requestId();

        mvc.perform(post("/admin/interviews/{id}/cancel", id).with(user(student).roles("STUDENT")).with(csrf()))
                .andExpect(status().isForbidden());
        assertEquals("PENDING", requestStatus(id));
    }

    @Test
    void unknownInterviewModeIsRejectedBeforeSaving() throws Exception {
        mvc.perform(post(NEW_REQUEST, profileId).with(user(partner).roles("PARTNER")).with(csrf())
                        .param("position", "Backend Developer").param("mode", "UNSUPPORTED")
                        .param("proposedTime", now().plusDays(1).toString()))
                .andExpect(model().attributeHasFieldErrors("form", "mode"))
                .andExpect(content().string(containsString("Chọn hình thức phỏng vấn hợp lệ.")));
        assertEquals(0L, requestCount());
    }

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
                .andExpect(content().string(containsString("Đã gửi")));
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

    @Test
    void adminForwardsOnlyOnceAndOwnerAcceptsTheProposedTime() throws Exception {
        LocalDateTime proposed = now().plusDays(1);
        String seededAdmin = "admin@careerconnect.example.com";
        long initialAdminNotices = noticeCount(seededAdmin, "INTERVIEW_CREATED");
        mvc.perform(submit(partner, proposed)).andExpect(redirectedUrl("/partner/interviews"));
        assertEquals(initialAdminNotices + 1, noticeCount(seededAdmin, "INTERVIEW_CREATED"));
        assertEquals(0, noticeCount(student, "INTERVIEW_FORWARDED"));
        long id = requestId();
        var admin = user("admin@example.com").roles("ADMIN");
        var owner = user(student).roles("STUDENT");
        String strangerEmail = marker + "-stranger@example.com";
        jdbc.update("""
                INSERT INTO users (email, password_hash, full_name, role)
                VALUES (?, 'test', 'Another candidate', 'STUDENT')
                """, strangerEmail);
        var stranger = user(strangerEmail).roles("STUDENT");

        mvc.perform(get("/admin/interviews").with(admin))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/admin/interviews/" + id + "/forward")));
        mvc.perform(get("/me/interviews").with(owner))
                .andExpect(content().string(not(containsString("Backend Developer"))));
        mvc.perform(post("/me/interviews/{id}/accept", id).with(owner).with(csrf()))
                .andExpect(flash().attributeExists("errorMessage"));

        mvc.perform(post("/admin/interviews/{id}/forward", id).with(admin).with(csrf()))
                .andExpect(flash().attributeExists("successMessage"));
        mvc.perform(post("/admin/interviews/{id}/forward", id).with(admin).with(csrf()))
                .andExpect(flash().attributeExists("errorMessage"));
        assertEquals(1, noticeCount(student, "INTERVIEW_FORWARDED"));
        mvc.perform(get("/me/interviews").with(stranger))
                .andExpect(content().string(not(containsString("Backend Developer"))));
        mvc.perform(post("/me/interviews/{id}/accept", id).with(stranger).with(csrf()))
                .andExpect(flash().attributeExists("errorMessage"));
        mvc.perform(submit(colleague, now().plusDays(2)))
                .andExpect(model().attributeExists("errorMessage"));
        mvc.perform(get("/me/interviews").with(owner))
                .andExpect(content().string(containsString("/me/interviews/" + id + "/accept")));
        mvc.perform(post("/me/interviews/{id}/accept", id).with(owner).with(csrf()))
                .andExpect(flash().attributeExists("successMessage"));
        assertEquals("ACCEPTED", requestStatus(id));
        assertEquals(1, noticeCount(partner, "INTERVIEW_ANSWERED"));
        assertEquals(0, noticeCount(colleague, "INTERVIEW_ANSWERED"));
        long replyNoticeId = jdbc.queryForObject("""
                SELECT n.id FROM notifications n JOIN users u ON u.id = n.user_id
                WHERE u.email = ? AND n.type = 'INTERVIEW_ANSWERED'
                """, Long.class, partner);
        mvc.perform(post("/notifications/{id}/read", replyNoticeId)
                        .with(user(partner).roles("PARTNER")).with(csrf()))
                .andExpect(redirectedUrl("/partner/interviews#interview-" + id));
        assertEquals(proposed, jdbc.queryForObject("SELECT proposed_time FROM interview_requests WHERE id = ?",
                (rs, row) -> rs.getObject(1, LocalDateTime.class), id));
        mvc.perform(get("/partner/interviews").with(user(partner).roles("PARTNER")))
                .andExpect(content().string(containsString("Lịch đã chốt")));

        mvc.perform(post("/admin/interviews/{id}/cancel", id).with(admin).with(csrf()))
                .andExpect(flash().attributeExists("successMessage"));
        assertEquals("CANCELLED", requestStatus(id));
        mvc.perform(get("/me/interviews").with(owner))
                .andExpect(content().string(containsString("Đã hủy")));
    }

    @Test
    void declineRequiresReasonAndCannotBeOverwritten() throws Exception {
        mvc.perform(submit(partner, now().plusDays(1))).andExpect(redirectedUrl("/partner/interviews"));
        long id = requestId();
        var admin = user("admin@example.com").roles("ADMIN");
        var owner = user(student).roles("STUDENT");
        mvc.perform(post("/admin/interviews/{id}/forward", id)
                        .with(user(partner).roles("PARTNER")).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/interviews/{id}/forward", id).with(admin).with(csrf()))
                .andExpect(flash().attributeExists("successMessage"));
        mvc.perform(post("/me/interviews/{id}/decline", id).with(owner).with(csrf()).param("reason", "   "))
                .andExpect(flash().attributeExists("errorMessage"));
        assertEquals("FORWARDED", requestStatus(id));
        mvc.perform(post("/me/interviews/{id}/decline", id).with(owner).with(csrf())
                        .param("reason", "Schedule conflict"))
                .andExpect(flash().attributeExists("successMessage"));
        mvc.perform(post("/me/interviews/{id}/accept", id).with(owner).with(csrf()))
                .andExpect(flash().attributeExists("errorMessage"));
        assertEquals("DECLINED", requestStatus(id));
        mvc.perform(get("/partner/interviews").with(user(partner).roles("PARTNER")))
                .andExpect(content().string(containsString("Schedule conflict")));
    }

    private long requestId() {
        return jdbc.queryForObject("SELECT id FROM interview_requests WHERE profile_id = ?", Long.class, profileId);
    }

    private long noticeCount(String email, String type) {
        return jdbc.queryForObject("""
                SELECT COUNT(*) FROM notifications n JOIN users u ON u.id = n.user_id
                WHERE u.email = ? AND n.type = ?
                """, Long.class, email, type);
    }

    private String requestStatus(long id) {
        return jdbc.queryForObject("SELECT status FROM interview_requests WHERE id = ?", String.class, id);
    }

    private static LocalDateTime now() {
        return LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh")).truncatedTo(ChronoUnit.MINUTES);
    }
}
