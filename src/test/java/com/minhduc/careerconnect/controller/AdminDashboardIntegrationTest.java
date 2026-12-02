package com.minhduc.careerconnect.controller;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.minhduc.careerconnect.repository.AdminDashboardRepository;
import com.minhduc.careerconnect.repository.AdminDashboardRepository.Metric;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminDashboardIntegrationTest {

    @Autowired
    private AdminDashboardRepository dashboard;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MockMvc mvc;

    @Test
    void aggregatesRecordsAndFillsEmptyDaysInThirtyDayWindow() {
        LocalDate today = LocalDate.of(2090, 12, 3);
        LocalDate firstDay = today.minusDays(29);
        List<Metric> baseline = dashboard.load(today).registrations();
        insertAccount("STUDENT", firstDay.minusDays(1));
        insertAccount("STUDENT", firstDay);
        insertAccount("STUDENT", today);
        insertAccount("STUDENT", today.plusDays(1));
        insertAccount("PARTNER", today);

        var result = dashboard.load(today);
        assertEquals(30, result.registrations().size());
        assertEquals(baseline.get(0).count() + 1, result.registrations().get(0).count());
        assertEquals(baseline.get(29).count() + 1, result.registrations().get(29).count());
        assertEquals(baseline.subList(1, 29), result.registrations().subList(1, 29));
        assertEquals(jdbc.queryForObject("SELECT COUNT(*) FROM profiles", Long.class).longValue(),
                result.profiles().stream().mapToLong(Metric::count).sum());
        assertEquals(jdbc.queryForObject("SELECT COUNT(*) FROM interview_requests", Long.class).longValue(),
                result.interviews().stream().mapToLong(Metric::count).sum());
        assertTrue(result.skills().size() <= 10);
        for (int i = 1; i < result.skills().size(); i++) {
            assertTrue(result.skills().get(i - 1).count() >= result.skills().get(i).count());
        }
    }

    @Test
    void onlyAdminCanReadDashboardAndHtmlContainsChartInputs() throws Exception {
        mvc.perform(get("/admin").with(user("partner@example.com").roles("PARTNER")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/admin").with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("chart.umd.min.js")))
                .andExpect(content().string(containsString("admin-dashboard.js")))
                .andExpect(content().string(containsString("Top 10 kỹ năng phổ biến")))
                .andExpect(content().string(containsString("Đã chuyển")));
    }

    private void insertAccount(String role, LocalDate date) {
        jdbc.update("""
                INSERT INTO users (email, password_hash, full_name, role, created_at)
                VALUES (?, 'test', 'Dashboard test', ?, ?)
                """, UUID.randomUUID() + "@example.com", role, date.atStartOfDay());
    }
}
