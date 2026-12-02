package com.minhduc.careerconnect.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Page;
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
import com.minhduc.careerconnect.dto.CandidateSearch;
import com.minhduc.careerconnect.dto.CandidateSearch.Result;
import com.minhduc.careerconnect.dto.CandidateSearch.SkillRequirement;
import com.minhduc.careerconnect.dto.CandidateSearch.Sort;
import com.minhduc.careerconnect.dto.SkillCategory;
import com.minhduc.careerconnect.repository.CandidateSearchRepository;
import com.minhduc.careerconnect.repository.ShortlistRepository;
import com.minhduc.careerconnect.repository.SkillRepository;
import com.minhduc.careerconnect.repository.SkillRepository.Skill;

@WebMvcTest(controllers = PartnerCandidateController.class)
@Import({SecurityConfig.class, PasswordConfig.class, RoleBasedSuccessHandler.class, LoginFailureHandler.class})
@WithMockUser(roles = "PARTNER")
class PartnerCandidateControllerTest {

    @Test
    void blankSkillRowIsIgnoredWithoutShiftingOtherThresholds() throws Exception {
        CandidateSearch filter = new CandidateSearch("", "", List.of(new SkillRequirement(3, 4)), Sort.UPDATED);
        when(candidates.search(filter, 1)).thenReturn(Page.empty());

        mvc.perform(get(URL).param("skill", "", "3").param("level", "1", "4"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("filter", filter));
        verify(candidates).search(filter, 1);
    }

    @Test
    void mismatchedSkillAndLevelCountsSkipQuery() throws Exception {
        mvc.perform(get(URL).param("skill", "2", "3").param("level", "4"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("filterError"));
        verifyNoInteractions(candidates);
    }

    @Test
    void anonymousUserIsRedirectedBeforeSearchRuns() throws Exception {
        mvc.perform(get(URL).with(anonymous())).andExpect(redirectedUrl("/login"));
        verifyNoInteractions(candidates);
    }

    private static final String URL = "/partner/candidates";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private UserDetailsService users;

    @MockitoBean
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private CandidateSearchRepository candidates;

    @MockitoBean
    private ShortlistRepository shortlist;

    @MockitoBean
    private SkillRepository skills;

    @BeforeEach
    void givenSkillOptions() {
        SkillCategory category = SkillCategory.values()[0];
        when(skills.search(null, null, "SHOWN")).thenReturn(List.of(
                new Skill(2, "Java", category, false, 0),
                new Skill(3, "Spring", category, false, 0)));
    }

    @Test
    void paginationKeepsBothSkillLevelsAndOtherFilters() throws Exception {
        CandidateSearch filter = new CandidateSearch("Java + Spring", "Hà Nội",
                List.of(new SkillRequirement(2, 4), new SkillRequirement(3, 2)), Sort.COMPLETENESS);
        when(candidates.search(filter, 1)).thenReturn(new PageImpl<>(
                List.of(new Result(5, "Ung Vien Mau", "Backend", "Hà Nội", 85, LocalDateTime.of(2026, 12, 1, 9, 0))),
                PageRequest.of(0, 10), 11));

        mvc.perform(get(URL).param("q", "Java + Spring").param("location", "Hà Nội")
                        .param("sort", "COMPLETENESS").param("skill", "2", "3").param("level", "4", "2"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ung Vien Mau")))
                .andExpect(content().string(containsString("q=Java%20%2B%20Spring")))
                .andExpect(content().string(containsString("sort=COMPLETENESS&amp;skill=2&amp;skill=3&amp;level=4&amp;level=2&amp;page=2")));
    }

    @Test
    void malformedLevelDoesNotRunSearch() throws Exception {
        mvc.perform(get(URL).param("skill", "2").param("level", "6"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("role=\"alert\"")));

        verifyNoInteractions(candidates);
    }

    @Test
    void studentCannotSearch() throws Exception {
        mvc.perform(get(URL).with(user("sv@example.com").roles("STUDENT")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(candidates);
    }
}
