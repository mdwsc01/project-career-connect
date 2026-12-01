package com.minhduc.careerconnect.controller;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import com.minhduc.careerconnect.exception.BusinessException;
import com.minhduc.careerconnect.service.ProfileStatusService;

class MyProfileControllerTest {

    @Test
    void submit_secondTabWithoutReferer_redirectsToProfileWithError() throws Exception {
        String email = "student@example.com";
        String message = "Hồ sơ đang chờ duyệt, không cần gửi lại.";
        ProfileStatusService profileStatusService = mock(ProfileStatusService.class);
        doNothing().doThrow(new BusinessException(message)).when(profileStatusService).submit(email);

        MockMvc mvc = standaloneSetup(new MyProfileController(
                null, null, null, null, null, null, profileStatusService, null, null))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        MockHttpSession session = new MockHttpSession();

        mvc.perform(post("/me/profile/submit").session(session).principal(() -> email))
                .andExpect(redirectedUrl("/me/profile"))
                .andExpect(flash().attributeExists("successMessage"));

        mvc.perform(post("/me/profile/submit").session(session).principal(() -> email))
                .andExpect(redirectedUrl("/me/profile"))
                .andExpect(flash().attribute("errorMessage", message))
                .andExpect(flash().attributeCount(1));
    }
}
