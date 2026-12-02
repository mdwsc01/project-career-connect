package com.minhduc.careerconnect.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.minhduc.careerconnect.config.LoginFailureHandler;
import com.minhduc.careerconnect.config.PasswordConfig;
import com.minhduc.careerconnect.config.RoleBasedSuccessHandler;
import com.minhduc.careerconnect.config.SecurityConfig;
import com.minhduc.careerconnect.dto.ProfilePreview;
import com.minhduc.careerconnect.dto.ProfileStatus;
import com.minhduc.careerconnect.repository.ProfileRepository;
import com.minhduc.careerconnect.repository.NotificationRepository;
import com.minhduc.careerconnect.repository.ProfileReviewRepository;
import com.minhduc.careerconnect.repository.ProfileReviewRepository.PendingProfile;
import com.minhduc.careerconnect.repository.ProfileReviewRepository.Review;
import com.minhduc.careerconnect.service.AdminProfileReviewService;
import com.minhduc.careerconnect.service.ProfilePreviewService;

@WebMvcTest(controllers = AdminProfileReviewController.class)
@Import({SecurityConfig.class, PasswordConfig.class, RoleBasedSuccessHandler.class, LoginFailureHandler.class,
        AdminProfileReviewService.class})
@WithMockUser(username = "admin@example.com", roles = "ADMIN")
class AdminProfileReviewControllerTest {

    @MockitoBean
    private NotificationRepository notifications;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private UserDetailsService users;

    @MockitoBean
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private ProfileRepository profiles;

    @MockitoBean
    private ProfileReviewRepository reviews;

    @MockitoBean
    private ProfilePreviewService previews;

    @Test
    void queueRendersSecondPage() throws Exception {
        PageRequest secondPage = PageRequest.of(1, 10);
        when(reviews.findPending(secondPage)).thenReturn(new PageImpl<>(
                List.of(new PendingProfile(7, "Nguyễn Văn An", "sv01@example.com", null)), secondPage, 11));

        mvc.perform(get("/admin/reviews").param("page", "2"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Trang 2/2")))
                .andExpect(content().string(containsString("/admin/reviews/7")));
    }

    @Test
    void detailRendersProfileAndHistory() throws Exception {
        when(previews.getPreview(7)).thenReturn(new ProfilePreview(7, "Nguyễn Văn An", null, null,
                "Giới thiệu sinh viên", null, null, null, null, "PENDING", false,
                List.of(), Map.of(), List.of(), List.of()));
        when(reviews.findHistory(7)).thenReturn(List.of(new Review("Quản trị viên", "admin@example.com",
                LocalDateTime.of(2026, 11, 30, 16, 30), "REJECTED", "Bổ sung dự án")));

        mvc.perform(get("/admin/reviews/7"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Giới thiệu sinh viên")))
                .andExpect(content().string(containsString("Bổ sung dự án")))
                .andExpect(content().string(containsString("/admin/reviews/7/reject")));
    }

    @Test
    void rejectRequiresNonblankReason() throws Exception {
        mvc.perform(post("/admin/reviews/7/reject").with(csrf()).param("reason", "   "))
                .andExpect(redirectedUrl("/admin/reviews/7"))
                .andExpect(flash().attribute("errorMessage", "Vui lòng nhập lý do từ chối."));

        verifyNoInteractions(profiles, reviews);
    }

    @Test
    void rejectRecordsReviewerAndTrimmedReason() throws Exception {
        when(profiles.updateStatus(7, ProfileStatus.PENDING, ProfileStatus.REJECTED)).thenReturn(1);
        when(reviews.addReview(7, "admin@example.com", ProfileStatus.REJECTED, "Bổ sung dự án")).thenReturn(1);

        mvc.perform(post("/admin/reviews/7/reject").with(csrf()).param("reason", "  Bổ sung dự án  "))
                .andExpect(redirectedUrl("/admin/reviews/7"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(reviews).addReview(7, "admin@example.com", ProfileStatus.REJECTED, "Bổ sung dự án");
    }

    @Test
    void secondApprovalDoesNotRecordAnotherReview() throws Exception {
        when(profiles.updateStatus(7, ProfileStatus.PENDING, ProfileStatus.APPROVED)).thenReturn(1, 0);
        when(reviews.addReview(7, "admin@example.com", ProfileStatus.APPROVED, null)).thenReturn(1);

        mvc.perform(post("/admin/reviews/7/approve").with(csrf()))
                .andExpect(flash().attributeExists("successMessage"));
        mvc.perform(post("/admin/reviews/7/approve").with(csrf()))
                .andExpect(flash().attributeExists("errorMessage"));

        verify(reviews).addReview(7, "admin@example.com", ProfileStatus.APPROVED, null);
    }

    @Test
    void studentCannotReadQueueOrApproveAndAdminNeedsCsrf() throws Exception {
        mvc.perform(get("/admin/reviews").with(user("student@example.com").roles("STUDENT")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/reviews/7/approve").with(csrf())
                        .with(user("student@example.com").roles("STUDENT")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/reviews/7/approve"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(profiles, reviews);
    }
}
