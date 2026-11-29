package com.minhduc.careerconnect.controller;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.minhduc.careerconnect.dto.MyProfileForm;
import com.minhduc.careerconnect.dto.SkillCategory;
import com.minhduc.careerconnect.dto.SkillLevel;
import com.minhduc.careerconnect.repository.CertificateRepository.Certificate;
import com.minhduc.careerconnect.repository.EducationRepository.Education;
import com.minhduc.careerconnect.repository.ProfileSkillRepository.MySkill;
import com.minhduc.careerconnect.repository.ProjectRepository.Project;
import com.minhduc.careerconnect.repository.ProfileRepository.MyProfile;
import com.minhduc.careerconnect.service.AvatarService;
import com.minhduc.careerconnect.service.CertificateService;
import com.minhduc.careerconnect.service.EducationService;
import com.minhduc.careerconnect.service.MyProfileService;
import com.minhduc.careerconnect.service.ProfileCompletenessCalculator;
import com.minhduc.careerconnect.service.MySkillService;
import com.minhduc.careerconnect.service.ProjectService;

/** Trang "Hồ sơ của tôi" - chỉ STUDENT (SecurityConfig chặn /me/**), chỉ hồ sơ của chính mình. */
@Controller
@RequestMapping("/me/profile")
public class MyProfileController {

    private static final int MIN_AGE = 15;
    private static final LocalDate MIN_DATE = LocalDate.of(1950, 1, 1);

    private final MyProfileService myProfileService;
    private final EducationService educationService;
    private final MySkillService mySkillService;
    private final ProjectService projectService;
    private final CertificateService certificateService;
    private final ProfileCompletenessCalculator completenessCalculator;

    public MyProfileController(MyProfileService myProfileService, EducationService educationService,
                               MySkillService mySkillService, ProjectService projectService,
                               CertificateService certificateService,
                               ProfileCompletenessCalculator completenessCalculator) {
        this.myProfileService = myProfileService;
        this.educationService = educationService;
        this.mySkillService = mySkillService;
        this.projectService = projectService;
        this.certificateService = certificateService;
        this.completenessCalculator = completenessCalculator;
    }

    @GetMapping
    public String view(Principal principal, Model model) {
        String email = principal.getName();
        MyProfile profile = myProfileService.getMyProfile(email);
        List<Education> educations = educationService.getMyEducations(email);
        Map<SkillCategory, List<MySkill>> skillGroups = mySkillService.getMySkillsGrouped(email);
        List<Project> projects = projectService.getMyProjects(email);
        List<Certificate> certificates = certificateService.getMyCertificates(email);

        model.addAttribute("profile", profile);
        model.addAttribute("avatarInitial", AvatarService.initialOf(profile.fullName()));
        model.addAttribute("avatarColor", AvatarService.colorOf(profile.fullName()));
        model.addAttribute("educations", educations);
        model.addAttribute("skillGroups", skillGroups);
        model.addAttribute("levels", SkillLevel.values());
        model.addAttribute("projects", projects);
        model.addAttribute("maxProjects", ProjectService.MAX_PROJECTS);
        model.addAttribute("certificates", certificates);

        // Mức hoàn thiện (task T4E7972): tính từ dữ liệu vừa tải ở trên, không truy vấn thêm
        int skillCount = skillGroups.values().stream().mapToInt(List::size).sum();
        model.addAttribute("completeness", completenessCalculator.calculate(new ProfileCompletenessCalculator.Input(
                profile.hasAvatar(), profile.desiredPosition(), profile.desiredWorkLocation(), profile.phone(),
                profile.dateOfBirth(), profile.summary(), educations.size(), skillCount, projects.size(),
                certificates.size())));
        return "me/profile";
    }

    @GetMapping("/edit")
    public String editForm(Principal principal, Model model) {
        model.addAttribute("form", myProfileService.toForm(myProfileService.getMyProfile(principal.getName())));
        return "me/profile-edit";
    }

    @PostMapping("/edit")
    public String update(@Valid @ModelAttribute("form") MyProfileForm form, BindingResult bindingResult,
                         Principal principal, RedirectAttributes redirectAttributes) {
        validateBirthDateRange(form, bindingResult);
        if (bindingResult.hasErrors()) {
            return "me/profile-edit"; // lỗi hiện dưới từng ô, dữ liệu đã nhập được giữ lại
        }
        myProfileService.update(principal.getName(), form);
        redirectAttributes.addFlashAttribute("successMessage", "Đã lưu hồ sơ.");
        return "redirect:/me/profile";
    }

    /** Ngoài @Past: không trước 1950 và đủ 15 tuổi. */
    private void validateBirthDateRange(MyProfileForm form, BindingResult bindingResult) {
        LocalDate dob = form.getDateOfBirth();
        if (dob == null || bindingResult.hasFieldErrors("dateOfBirth")) {
            return;
        }
        if (dob.isBefore(MIN_DATE)) {
            bindingResult.rejectValue("dateOfBirth", "range", "Ngày sinh không hợp lệ (phải từ năm 1950 trở đi)");
        } else if (dob.isAfter(LocalDate.now().minusYears(MIN_AGE))) {
            bindingResult.rejectValue("dateOfBirth", "range", "Bạn phải từ " + MIN_AGE + " tuổi trở lên");
        }
    }
}
