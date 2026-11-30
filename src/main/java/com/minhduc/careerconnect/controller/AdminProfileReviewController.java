package com.minhduc.careerconnect.controller;

import java.security.Principal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.minhduc.careerconnect.dto.ProfilePreview;
import com.minhduc.careerconnect.dto.ProfileStatus;
import com.minhduc.careerconnect.dto.SkillLevel;
import com.minhduc.careerconnect.exception.BusinessException;
import com.minhduc.careerconnect.repository.ProfileReviewRepository;
import com.minhduc.careerconnect.repository.ProfileReviewRepository.PendingProfile;
import com.minhduc.careerconnect.service.AdminProfileReviewService;
import com.minhduc.careerconnect.service.AvatarService;
import com.minhduc.careerconnect.service.ProfilePreviewService;

@Controller
@RequestMapping("/admin/reviews")
public class AdminProfileReviewController {

    private static final int PAGE_SIZE = 10;

    private final ProfileReviewRepository reviews;
    private final ProfilePreviewService previews;
    private final AdminProfileReviewService reviewService;

    public AdminProfileReviewController(ProfileReviewRepository reviews, ProfilePreviewService previews,
                                        AdminProfileReviewService reviewService) {
        this.reviews = reviews;
        this.previews = previews;
        this.reviewService = reviewService;
    }

    @GetMapping
    public String queue(@RequestParam(defaultValue = "1") int page, Model model) {
        int pageNumber = Math.max(1, page);
        Page<PendingProfile> queue = reviews.findPending(PageRequest.of(pageNumber - 1, PAGE_SIZE));
        if (pageNumber > Math.max(1, queue.getTotalPages())) {
            return "redirect:/admin/reviews?page=" + Math.max(1, queue.getTotalPages());
        }
        model.addAttribute("queue", queue);
        model.addAttribute("pageNumber", pageNumber);
        return "admin/reviews/list";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable long id, Model model) {
        ProfilePreview preview = previews.getPreview(id);
        model.addAttribute("p", preview);
        model.addAttribute("avatarInitial", AvatarService.initialOf(preview.fullName()));
        model.addAttribute("avatarColor", AvatarService.colorOf(preview.fullName()));
        model.addAttribute("levels", SkillLevel.values());
        model.addAttribute("status", ProfileStatus.from(preview.status()));
        model.addAttribute("history", reviews.findHistory(id));
        model.addAttribute("maxReasonLength", AdminProfileReviewService.MAX_REASON_LENGTH);
        return "admin/reviews/detail";
    }

    @PostMapping("/{id}/approve")
    public String approve(@PathVariable long id, Principal principal, RedirectAttributes redirect) {
        try {
            reviewService.approve(id, principal.getName());
            redirect.addFlashAttribute("successMessage", "Đã duyệt và công khai hồ sơ.");
        } catch (BusinessException exception) {
            redirect.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/admin/reviews/" + id;
    }

    @PostMapping("/{id}/reject")
    public String reject(@PathVariable long id, @RequestParam(required = false) String reason,
                         Principal principal, RedirectAttributes redirect) {
        try {
            reviewService.reject(id, principal.getName(), reason);
            redirect.addFlashAttribute("successMessage", "Đã từ chối hồ sơ và lưu lý do.");
        } catch (BusinessException exception) {
            redirect.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/admin/reviews/" + id;
    }
}
