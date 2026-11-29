package com.minhduc.careerconnect.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Dữ liệu trang xem hồ sơ như đối tác sẽ thấy (task T4E7971).
 * Cố ý KHÔNG có email và số điện thoại.
 * Có các hàm profileId(), fullName(), hasAvatar(), avatarFile() để dùng chung fragment ảnh đại diện.
 */
public record ProfilePreview(long profileId, String fullName, String avatarFile, String headline, String summary,
                             String location, String desiredPosition, String desiredWorkLocation,
                             Integer yearsExperience, String status, boolean isPublic,
                             List<EducationItem> educations, Map<SkillCategory, List<SkillItem>> skillGroups,
                             List<ProjectItem> projects, List<CertificateItem> certificates) {

    public boolean hasAvatar() {
        return avatarFile != null && !avatarFile.isBlank();
    }

    public record EducationItem(String school, String degree, String major, LocalDate startDate, LocalDate endDate,
                                BigDecimal gpa) {
    }

    public record SkillItem(String name, int level) {
    }

    public record ProjectItem(String name, String role, String techStack, String githubUrl, String demoUrl,
                              String description) {
    }

    public record CertificateItem(String name, String issuer, LocalDate issuedDate, boolean hasFile) {
    }
}
