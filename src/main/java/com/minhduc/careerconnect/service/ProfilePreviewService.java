package com.minhduc.careerconnect.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.minhduc.careerconnect.dto.ProfilePreview;
import com.minhduc.careerconnect.dto.ProfileStatus;
import com.minhduc.careerconnect.dto.ProfilePreview.CertificateItem;
import com.minhduc.careerconnect.dto.ProfilePreview.EducationItem;
import com.minhduc.careerconnect.dto.ProfilePreview.ProjectItem;
import com.minhduc.careerconnect.dto.ProfilePreview.SkillItem;
import com.minhduc.careerconnect.dto.SkillCategory;
import com.minhduc.careerconnect.entity.CertificateEntity;
import com.minhduc.careerconnect.entity.EducationEntity;
import com.minhduc.careerconnect.entity.ProfileEntity;
import com.minhduc.careerconnect.entity.ProjectEntity;
import com.minhduc.careerconnect.exception.ResourceNotFoundException;
import com.minhduc.careerconnect.repository.ProfilePreviewRepository;
import com.minhduc.careerconnect.repository.ProfileRepository;
import com.minhduc.careerconnect.repository.ProfileViewRepository;

/** Dựng trang xem hồ sơ đầy đủ với số câu SQL cố định (task T4E7971). */
@Service
public class ProfilePreviewService {

    private final ProfilePreviewRepository previewRepository;
    private final ProfileRepository profileRepository;
    private final ProfileViewRepository views;

    public ProfilePreviewService(ProfilePreviewRepository previewRepository, ProfileRepository profileRepository,
                                 ProfileViewRepository views) {
        this.previewRepository = previewRepository;
        this.profileRepository = profileRepository;
        this.views = views;
    }

    @Transactional
    public ProfilePreview getPartnerPreview(long profileId, String viewerEmail) {
        if (views.recordPartnerView(profileId, viewerEmail) != 1) {
            throw new ResourceNotFoundException("Hồ sơ", profileId);
        }
        return requirePublic(getPreview(profileId));
    }

    @Transactional(readOnly = true)
    public ProfilePreview getPublicPreview(long profileId) {
        return requirePublic(getPreview(profileId));
    }

    private static ProfilePreview requirePublic(ProfilePreview preview) {
        if (!preview.isPublic() || ProfileStatus.from(preview.status()) != ProfileStatus.APPROVED) {
            throw new ResourceNotFoundException("Hồ sơ", preview.profileId());
        }
        return preview;
    }

    /** Xem trước hồ sơ của chính mình (gọi nội bộ getPreview nên transaction phải đặt ở đây). */
    @Transactional(readOnly = true)
    public ProfilePreview getMyPreview(String ownerEmail) {
        long profileId = profileRepository.findByOwnerEmail(ownerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ của bạn"))
                .profileId();
        return getPreview(profileId);
    }

    /**
     * Nạp hồ sơ bằng 4 câu JOIN FETCH trong cùng một transaction rồi chuyển sang DTO.
     * Việc chuyển sang DTO nằm trong transaction nên không phát sinh câu SQL lazy nào nữa.
     */
    @Transactional(readOnly = true)
    public ProfilePreview getPreview(long profileId) {
        ProfileEntity p = previewRepository.findWithUserAndSkills(profileId)
                .orElseThrow(() -> new ResourceNotFoundException("Hồ sơ", profileId));
        previewRepository.findWithEducations(profileId);
        previewRepository.findWithProjects(profileId);
        previewRepository.findWithCertificates(profileId);

        List<EducationItem> educations = p.getEducations().stream()
                .sorted(Comparator.comparing((EducationEntity e) -> e.getStartDate(),
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(e -> new EducationItem(e.getSchool(), e.getDegree(), e.getMajor(), e.getStartDate(),
                        e.getEndDate(), e.getGpa()))
                .toList();

        Map<SkillCategory, List<SkillItem>> skillGroups = new LinkedHashMap<>();
        for (SkillCategory category : SkillCategory.values()) {
            skillGroups.put(category, new ArrayList<>());
        }
        p.getSkills().forEach(ps -> skillGroups
                .get(SkillCategory.valueOf(ps.getSkill().getCategory().toUpperCase()))
                .add(new SkillItem(ps.getSkill().getName(), ps.getLevel())));
        skillGroups.values().forEach(list ->
                list.sort(Comparator.comparingInt(SkillItem::level).reversed().thenComparing(SkillItem::name)));
        skillGroups.values().removeIf(List::isEmpty);

        List<ProjectItem> projects = p.getProjects().stream()
                .sorted(Comparator.comparing((ProjectEntity pr) -> pr.getId()).reversed())
                .map(pr -> new ProjectItem(pr.getName(), pr.getRole(), pr.getTechStack(), pr.getGithubUrl(),
                        pr.getDemoUrl(), pr.getDescription()))
                .toList();

        List<CertificateItem> certificates = p.getCertificates().stream()
                .sorted(Comparator.comparing((CertificateEntity c) -> c.getIssuedDate(),
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(c -> new CertificateItem(c.getName(), c.getIssuer(), c.getIssuedDate(), c.hasFile()))
                .toList();

        return new ProfilePreview(p.getId(), p.getUser().getFullName(), p.getAvatarFile(), p.getHeadline(),
                p.getSummary(), p.getLocation(), p.getDesiredPosition(), p.getDesiredWorkLocation(),
                p.getYearsExperience(), p.getStatus(), Boolean.TRUE.equals(p.getIsPublic()),
                educations, skillGroups, projects, certificates);
    }
}
