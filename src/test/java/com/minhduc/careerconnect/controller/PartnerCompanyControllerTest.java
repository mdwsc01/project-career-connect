package com.minhduc.careerconnect.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.util.HtmlUtils;

import com.minhduc.careerconnect.config.LoginFailureHandler;
import com.minhduc.careerconnect.config.PasswordConfig;
import com.minhduc.careerconnect.config.RoleBasedSuccessHandler;
import com.minhduc.careerconnect.config.SecurityConfig;
import com.minhduc.careerconnect.dto.CompanyForm;
import com.minhduc.careerconnect.exception.InvalidFileException;
import com.minhduc.careerconnect.repository.CompanyRepository.PartnerCompany;
import com.minhduc.careerconnect.service.PartnerCompanyService;

@WebMvcTest(controllers = PartnerCompanyController.class)
@Import({SecurityConfig.class, PasswordConfig.class, RoleBasedSuccessHandler.class, LoginFailureHandler.class})
@WithMockUser(username = "partner@example.com", roles = "PARTNER")
class PartnerCompanyControllerTest {

    private static final String EMAIL = "partner@example.com";
    private static final String URL = "/partner/company";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private UserDetailsService users;

    @MockitoBean
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private PartnerCompanyService companies;

    @Test
    void rendersOwnCompanyAndLogo() throws Exception {
        givenCompany();

        mvc.perform(get(URL).param("companyId", "99"))
                .andExpect(status().isOk())
                .andExpect(result -> assertThat(HtmlUtils.htmlUnescape(result.getResponse().getContentAsString()),
                        containsString("Công ty mẫu")))
                .andExpect(content().string(containsString(URL + "/logo")));

        verify(companies).getCompany(EMAIL);
    }

    @Test
    void multipartUpdateUsesAuthenticatedPartnerAndBindsAllFields() throws Exception {
        MockMultipartFile logo = new MockMultipartFile("logo", "logo.png", "image/png", new byte[] {1});
        CompanyForm expected = new CompanyForm("Tên mới", "Phần mềm", "10–50", "Hà Nội",
                "https://example.com", "Giới thiệu");

        mvc.perform(multipart(URL).file(logo).with(csrf())
                        .param("companyId", "99").param("name", expected.name()).param("industry", expected.industry())
                        .param("sizeRange", expected.sizeRange()).param("address", expected.address())
                        .param("website", expected.website()).param("description", expected.description()))
                .andExpect(redirectedUrl(URL))
                .andExpect(flash().attributeExists("successMessage"));

        verify(companies).update(EMAIL, expected, logo);
    }

    @Test
    void rejectsBlankNameAndInvalidWebsite() throws Exception {
        givenCompany();

        mvc.perform(multipart(URL).with(csrf()).param("name", " ").param("website", "javascript:alert(1)"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "name", "website"));
    }

    @Test
    void rejectsWebsiteWithUnknownTopLevelDomain() throws Exception {
        givenCompany();

        mvc.perform(multipart(URL).with(csrf()).param("name", "Công ty mẫu")
                        .param("website", "https://binhminh-soft.example.com123.ababab.ababab.abab"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "website"));

        verify(companies, never()).update(any(), any(), any());
    }

    @Test
    void preservesEnteredDetailsWhenLogoIsRejected() throws Exception {
        givenCompany();
        MockMultipartFile logo = new MockMultipartFile("logo", "logo.png", "image/png", new byte[] {1});
        doThrow(new InvalidFileException("File vượt quá 2MB")).when(companies).update(eq(EMAIL), any(), eq(logo));

        mvc.perform(multipart(URL).file(logo).with(csrf()).param("name", "Tên đã nhập"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("File vượt quá 2MB")))
                .andExpect(result -> assertThat(HtmlUtils.htmlUnescape(result.getResponse().getContentAsString()),
                        containsString("Tên đã nhập")));
    }

    @Test
    void studentCannotAccessLogoOrUpdateAndPartnerNeedsCsrf() throws Exception {
        mvc.perform(get(URL + "/logo").with(user("student@example.com").roles("STUDENT")))
                .andExpect(status().isForbidden());
        mvc.perform(multipart(URL).with(csrf()).with(user("student@example.com").roles("STUDENT")))
                .andExpect(status().isForbidden());
        mvc.perform(multipart(URL)).andExpect(status().isForbidden());

        verifyNoInteractions(companies);
    }

    private void givenCompany() {
        when(companies.getCompany(EMAIL)).thenReturn(new PartnerCompany(1,
                new CompanyForm("Công ty mẫu", null, null, null, null, null), "logo.png"));
    }
}
