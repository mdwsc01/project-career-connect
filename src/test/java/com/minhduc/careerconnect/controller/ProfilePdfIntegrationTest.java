package com.minhduc.careerconnect.controller;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProfilePdfIntegrationTest {

    private static final String STUDENT = "sv01@example.com";
    private static final String PARTNER = "doitac1@example.com";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void ownerCanDownloadPrivateProfileWithVietnameseAndContact() throws Exception {
        jdbc.update("UPDATE profiles SET status = 'DRAFT', is_public = FALSE, phone = '0900000001' WHERE id = 1");

        byte[] bytes = mvc.perform(get("/me/profile/pdf").with(user(STUDENT).roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"ho-so.pdf\""))
                .andReturn().getResponse().getContentAsByteArray();
        try (var pdf = Loader.loadPDF(bytes)) {
            String text = new PDFTextStripper().getText(pdf);
            assertTrue(pdf.getNumberOfPages() <= 2);
            assertTrue(text.contains("Nguyễn Văn An"));
            assertTrue(text.contains("Kỹ năng"));
            assertTrue(text.contains(STUDENT));
            assertTrue(text.contains("0900000001"));
        }
    }

    @Test
    void partnerPdfOmitsContactAndRedactsCommonPatternsInText() throws Exception {
        jdbc.update("""
                UPDATE profiles SET status = 'APPROVED', is_public = TRUE, phone = '0900000001',
                    summary = 'Giới thiệu: sv01@example.com, 090 000 0001 & Java.' WHERE id = 1
                """);

        byte[] bytes = mvc.perform(get("/partner/candidates/1/pdf").with(user(PARTNER).roles("PARTNER")))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn().getResponse().getContentAsByteArray();
        try (var pdf = Loader.loadPDF(bytes)) {
            String text = new PDFTextStripper().getText(pdf);
            assertTrue(pdf.getNumberOfPages() <= 2);
            assertTrue(text.contains("Nguyễn Văn An"));
            assertTrue(text.contains("Java"));
            assertFalse(text.contains(STUDENT));
            assertFalse(text.contains("090 000 0001"));
            assertFalse(text.contains("0900000001"));
            assertFalse(text.contains("Số điện thoại"));
        }
    }

    @Test
    void privatePdfIsUnavailableToPartnerAndStudentCannotUsePartnerRoute() throws Exception {
        jdbc.update("UPDATE profiles SET status = 'DRAFT', is_public = FALSE WHERE id = 1");

        mvc.perform(get("/partner/candidates/1/pdf").with(user(PARTNER).roles("PARTNER")))
                .andExpect(status().isNotFound());
        mvc.perform(get("/partner/candidates/1/pdf").with(user(STUDENT).roles("STUDENT")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/me/profile/pdf").with(user(PARTNER).roles("PARTNER")))
                .andExpect(status().isForbidden());
    }
}
