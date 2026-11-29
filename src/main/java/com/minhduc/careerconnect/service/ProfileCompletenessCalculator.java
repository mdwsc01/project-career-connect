package com.minhduc.careerconnect.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Component;

import com.minhduc.careerconnect.dto.ProfileCompleteness;
import com.minhduc.careerconnect.dto.ProfileCompleteness.Item;

/**
 * Tính % hoàn thiện hồ sơ theo trọng số từng phần (task T4E7972).
 * Cách tính được mô tả trong docs/profile-completeness.md - sửa trọng số ở đây thì sửa cả tài liệu.
 *
 * Class thuần: không truy cập DB, chỉ nhận dữ liệu đầu vào -> dễ unit test.
 */
@Component
public class ProfileCompletenessCalculator {

    public static final int W_AVATAR = 10;
    public static final int W_CAREER_GOAL = 10;
    public static final int W_PERSONAL = 10;
    public static final int W_SUMMARY = 15;
    public static final int W_EDUCATION = 15;
    public static final int W_SKILLS = 20;
    public static final int W_PROJECTS = 15;
    public static final int W_CERTIFICATES = 5;

    /** Giới thiệu bản thân tối thiểu bao nhiêu ký tự thì tính là đã có. */
    public static final int MIN_SUMMARY_LENGTH = 50;
    /** Tối thiểu bao nhiêu kỹ năng. */
    public static final int MIN_SKILLS = 3;

    /** Dữ liệu đầu vào: chỉ những gì cần để tính. */
    public record Input(boolean hasAvatar, String desiredPosition, String desiredWorkLocation, String phone,
                        LocalDate dateOfBirth, String summary, int educationCount, int skillCount,
                        int projectCount, int certificateCount) {
    }

    public ProfileCompleteness calculate(Input in) {
        List<Item> items = List.of(
                new Item("avatar", "Ảnh đại diện", W_AVATAR, in.hasAvatar(),
                        "Tải ảnh đại diện JPG/PNG", "/me/avatar"),
                new Item("careerGoal", "Vị trí và nơi làm việc mong muốn", W_CAREER_GOAL,
                        hasText(in.desiredPosition()) && hasText(in.desiredWorkLocation()),
                        "Nhập cả vị trí mong muốn và nơi làm việc mong muốn", "/me/profile/edit#desiredWorkLocation"),
                new Item("personal", "Ngày sinh và số điện thoại", W_PERSONAL,
                        in.dateOfBirth() != null && hasText(in.phone()),
                        "Nhập cả ngày sinh và số điện thoại (số điện thoại được ẩn với đối tác)",
                        "/me/profile/edit#dateOfBirth"),
                new Item("summary", "Giới thiệu bản thân", W_SUMMARY,
                        hasText(in.summary()) && in.summary().trim().length() >= MIN_SUMMARY_LENGTH,
                        "Viết giới thiệu bản thân từ " + MIN_SUMMARY_LENGTH + " ký tự", "/me/profile/edit#summary"),
                new Item("education", "Học vấn", W_EDUCATION, in.educationCount() >= 1,
                        "Thêm ít nhất 1 mục học vấn", "/me/educations/new"),
                new Item("skills", "Kỹ năng", W_SKILLS, in.skillCount() >= MIN_SKILLS,
                        "Thêm ít nhất " + MIN_SKILLS + " kỹ năng (hiện có " + in.skillCount() + ")", "/me/skills"),
                new Item("projects", "Dự án", W_PROJECTS, in.projectCount() >= 1,
                        "Thêm ít nhất 1 dự án", "/me/projects/new"),
                new Item("certificates", "Chứng chỉ", W_CERTIFICATES, in.certificateCount() >= 1,
                        "Thêm ít nhất 1 chứng chỉ", "/me/certificates/new"));

        int percent = items.stream().filter(Item::done).mapToInt(Item::weight).sum();
        return new ProfileCompleteness(percent, items);
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}
