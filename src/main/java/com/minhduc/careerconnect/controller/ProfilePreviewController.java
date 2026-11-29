package com.minhduc.careerconnect.controller;

import java.security.Principal;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.minhduc.careerconnect.dto.ProfilePreview;
import com.minhduc.careerconnect.dto.SkillLevel;
import com.minhduc.careerconnect.service.AvatarService;
import com.minhduc.careerconnect.service.ProfilePreviewService;

/**
 * Sinh viên xem trước hồ sơ của mình đúng như đối tác sẽ thấy (task T4E7971).
 */
@Controller
public class ProfilePreviewController {

    private final ProfilePreviewService previewService;

    public ProfilePreviewController(ProfilePreviewService previewService) {
        this.previewService = previewService;
    }

    @GetMapping("/me/profile/preview")
    public String preview(Principal principal, Model model) {
        ProfilePreview preview = previewService.getMyPreview(principal.getName());
        model.addAttribute("p", preview);
        model.addAttribute("avatarInitial", AvatarService.initialOf(preview.fullName()));
        model.addAttribute("avatarColor", AvatarService.colorOf(preview.fullName()));
        model.addAttribute("levels", SkillLevel.values());
        model.addAttribute("isPreview", true);
        return "profiles/view";
    }
}
