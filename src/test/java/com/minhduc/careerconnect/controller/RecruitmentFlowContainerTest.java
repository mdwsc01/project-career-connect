package com.minhduc.careerconnect.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

@SpringBootTest
@ActiveProfiles("dev")
@AutoConfigureMockMvc
@Testcontainers
@EnabledIfSystemProperty(named = "careerconnect.testcontainers", matches = "true")
class RecruitmentFlowContainerTest {

    private static final String EMAIL = "t4e7983-student@example.com";
    private static final String NAME = "Sinh vien Testcontainers";
    private static final String DEMO_PASSWORD = "Demo@1234";

    @Container
    static final MySQLContainer MYSQL = new MySQLContainer("mysql:8.4.3");

    @DynamicPropertySource
    static void mysqlProperties(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", MYSQL::getJdbcUrl);
        properties.add("spring.datasource.username", MYSQL::getUsername);
        properties.add("spring.datasource.password", MYSQL::getPassword);
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void partnerFindsStudentOnlyAfterRegistrationSubmissionAndApproval() throws Exception {
        mvc.perform(post("/register").with(csrf())
                        .param("fullName", NAME).param("email", EMAIL)
                        .param("password", DEMO_PASSWORD).param("confirmPassword", DEMO_PASSWORD))
                .andExpect(redirectedUrl("/login"));

        MockHttpSession student = login(EMAIL, "STUDENT");
        MockHttpSession admin = login("admin@careerconnect.example.com", "ADMIN");
        MockHttpSession partner = login("doitac1@example.com", "PARTNER");

        mvc.perform(post("/me/profile/edit").session(student).with(csrf())
                        .param("fullName", NAME).param("desiredPosition", "Backend Developer")
                        .param("desiredWorkLocation", "Hà Nội"))
                .andExpect(redirectedUrl("/me/profile"));
        mvc.perform(post("/me/educations/new").session(student).with(csrf())
                        .param("school", "Trường Kiểm thử").param("major", "Công nghệ thông tin")
                        .param("startDate", "2024-09-01"))
                .andExpect(flash().attributeExists("successMessage"));
        mvc.perform(post("/me/projects/new").session(student).with(csrf())
                        .param("name", "Dự án thử").param("role", "Backend")
                        .param("techStack", "Java, MySQL").param("githubUrl", "https://github.com/example/demo"))
                .andExpect(flash().attributeExists("successMessage"));
        addSkill(student, "Java", "4");
        addSkill(student, "MySQL", "3");
        addSkill(student, "Git", "3");

        mvc.perform(post("/me/profile/submit").session(student).with(csrf()))
                .andExpect(redirectedUrl("/me/profile"))
                .andExpect(flash().attributeExists("successMessage"));

        mvc.perform(get("/admin/reviews").session(admin))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(EMAIL)));
        mvc.perform(get("/partner/candidates").session(partner).param("q", NAME))
                .andExpect(status().isOk())
                .andExpect(model().attribute("result", hasProperty("totalElements", is(0L))));

        Long profileId = jdbc.queryForObject("""
                SELECT p.id FROM profiles p JOIN users u ON u.id = p.user_id WHERE u.email = ?
                """, Long.class, EMAIL);
        assertNotNull(profileId);
        mvc.perform(post("/admin/reviews/{id}/approve", profileId).session(admin).with(csrf()))
                .andExpect(flash().attributeExists("successMessage"));

        mvc.perform(get("/partner/candidates").session(partner).param("q", NAME).param("location", "Hà Nội"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(NAME)))
                .andExpect(content().string(containsString("/partner/candidates/" + profileId)));
    }

    private MockHttpSession login(String email, String role) throws Exception {
        var response = mvc.perform(formLogin("/login").userParameter("email").user(email).password(DEMO_PASSWORD))
                .andExpect(authenticated().withRoles(role))
                .andReturn();
        return (MockHttpSession) response.getRequest().getSession(false);
    }

    private void addSkill(MockHttpSession student, String name, String level) throws Exception {
        mvc.perform(post("/me/skills").session(student).with(csrf()).param("skillName", name).param("level", level))
                .andExpect(flash().attributeExists("successMessage"));
    }
}
