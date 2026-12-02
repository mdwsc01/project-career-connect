package com.minhduc.careerconnect.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.minhduc.careerconnect.dto.ProfilePreview;
import com.minhduc.careerconnect.dto.SkillLevel;
import com.minhduc.careerconnect.repository.ShortlistRepository;
import com.minhduc.careerconnect.service.AvatarService;
import com.minhduc.careerconnect.service.ProfilePreviewService;

/**
 * Trang xem trước của sinh viên và trang chi tiết hồ sơ công khai cho đối tác.
 */
@Controller
public class ProfilePreviewController {

    private final ProfilePreviewService previewService;
    private final ShortlistRepository shortlist;

    public ProfilePreviewController(ProfilePreviewService previewService, ShortlistRepository shortlist) {
        this.previewService = previewService;
        this.shortlist = shortlist;
    }

    @GetMapping("/me/profile/preview")
    public String preview(Principal principal, Model model) {
        return render(previewService.getMyPreview(principal.getName()), true, model);
    }

    @GetMapping("/partner/candidates/{id}")
    public String candidate(@PathVariable long id, Principal principal, Model model) {
        ProfilePreview preview = previewService.getPartnerPreview(id, principal.getName());
        model.addAttribute("shortlisted", shortlist.savedIds(principal.getName(), List.of(id)).contains(id));
        model.addAttribute("returnTo", "/partner/candidates/" + id);
        return render(preview, false, model);
    }

    private String render(ProfilePreview preview, boolean isPreview, Model model) {
        model.addAttribute("p", preview);
        model.addAttribute("avatarInitial", AvatarService.initialOf(preview.fullName()));
        model.addAttribute("avatarColor", AvatarService.colorOf(preview.fullName()));
        model.addAttribute("levels", SkillLevel.values());
        model.addAttribute("isPreview", isPreview);
        return "profiles/view";
    }
}
