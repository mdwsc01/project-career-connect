package com.minhduc.careerconnect.controller;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.minhduc.careerconnect.dto.MyProfileForm;
import com.minhduc.careerconnect.dto.ProfileCompleteness;
import com.minhduc.careerconnect.dto.ProfileStatus;
import com.minhduc.careerconnect.dto.SkillCategory;
import com.minhduc.careerconnect.dto.SkillLevel;
import com.minhduc.careerconnect.exception.BusinessException;
import com.minhduc.careerconnect.repository.CertificateRepository.Certificate;
import com.minhduc.careerconnect.repository.EducationRepository.Education;
import com.minhduc.careerconnect.repository.ProfileSkillRepository.MySkill;
import com.minhduc.careerconnect.repository.ProjectRepository.Project;
import com.minhduc.careerconnect.repository.ProfileRepository.MyProfile;
import com.minhduc.careerconnect.repository.ProfileReviewRepository;
import com.minhduc.careerconnect.repository.ProfileViewRepository;
import com.minhduc.careerconnect.service.AvatarService;
import com.minhduc.careerconnect.service.CertificateService;
import com.minhduc.careerconnect.service.EducationService;
import com.minhduc.careerconnect.service.MyProfileService;
import com.minhduc.careerconnect.service.ProfileCompletenessCalculator;
import com.minhduc.careerconnect.service.ProfileStatusService;
import com.minhduc.careerconnect.service.MySkillService;
import com.minhduc.careerconnect.service.ProjectService;

/**
 * Trang "Hồ sơ của tôi" - chỉ STUDENT (SecurityConfig chặn /me/**), chỉ hồ sơ của chính mình.
 */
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
    private final ProfileStatusService profileStatusService;
    private final ProfileReviewRepository profileReviewRepository;
    private final ProfileViewRepository profileViewRepository;

    public MyProfileController(MyProfileService myProfileService, EducationService educationService,
                               MySkillService mySkillService, ProjectService projectService,
                               CertificateService certificateService,
                               ProfileCompletenessCalculator completenessCalculator,
                               ProfileStatusService profileStatusService,
                               ProfileReviewRepository profileReviewRepository,
                               ProfileViewRepository profileViewRepository) {
        this.myProfileService = myProfileService;
        this.educationService = educationService;
        this.mySkillService = mySkillService;
        this.projectService = projectService;
        this.certificateService = certificateService;
        this.completenessCalculator = completenessCalculator;
        this.profileStatusService = profileStatusService;
        this.profileReviewRepository = profileReviewRepository;
        this.profileViewRepository = profileViewRepository;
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
        model.addAttribute("partnerViewCount", profileViewRepository.countByProfileId(profile.profileId()));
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
        ProfileCompleteness completeness = completenessCalculator.calculate(new ProfileCompletenessCalculator.Input(
                profile.hasAvatar(), profile.desiredPosition(), profile.desiredWorkLocation(), profile.phone(),
                profile.dateOfBirth(), profile.summary(), educations.size(), skillCount, projects.size(),
                certificates.size()));
        model.addAttribute("completeness", completeness);

        // Trạng thái hồ sơ (task T4E7973)
        ProfileStatus status = profile.statusEnum();
        model.addAttribute("status", status);
        model.addAttribute("submitBlockers", ProfileStatusService.submitBlockers(completeness.percent(), skillCount));
        model.addAttribute("minPercentToSubmit", ProfileStatusService.MIN_PERCENT_TO_SUBMIT);
        model.addAttribute("minSkillsToSubmit", ProfileStatusService.MIN_SKILLS_TO_SUBMIT);
        if (status == ProfileStatus.REJECTED) {
            profileReviewRepository.findLatestRejectComment(profile.profileId())
                    .ifPresent(comment -> model.addAttribute("rejectComment", comment));
        }
        return "me/profile";
    }

    /**
     * Gửi duyệt: Riêng tư / Bị từ chối -> Chờ duyệt (task T4E7973). Không đủ điều kiện -> BusinessException.
     */
    @PostMapping("/submit")
    public String submit(Principal principal, RedirectAttributes redirectAttributes) {
        profileStatusService.submit(principal.getName());
        redirectAttributes.addFlashAttribute("successMessage",
                "Đã gửi hồ sơ cho quản trị viên duyệt. Bạn có thể rút về Riêng tư bất kỳ lúc nào.");
        return "redirect:/me/profile";
    }

    /**
     * Rút về Riêng tư: hồ sơ không còn hiện với đối tác và không còn chờ duyệt (task T4E7973).
     */
    @PostMapping("/withdraw")
    public String withdraw(Principal principal, RedirectAttributes redirectAttributes) {
        profileStatusService.withdraw(principal.getName());
        redirectAttributes.addFlashAttribute("successMessage",
                "Đã chuyển hồ sơ về Riêng tư. Đối tác không còn xem được hồ sơ của bạn.");
        return "redirect:/me/profile";
    }

    @ExceptionHandler(BusinessException.class)
    public String handleProfileError(BusinessException exception, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        return "redirect:/me/profile";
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

    /**
     * Ngoài @Past: không trước 1950 và đủ 15 tuổi.
     */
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
