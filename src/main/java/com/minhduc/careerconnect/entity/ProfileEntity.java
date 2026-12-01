package com.minhduc.careerconnect.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import org.hibernate.annotations.Immutable;

/**
 * Bảng profiles - chỉ đọc, dùng cho trang xem hồ sơ (task T4E7971).
 * Các danh sách con mặc định LAZY; repository nạp chúng bằng JOIN FETCH để tránh N+1.
 * Dùng Set (không dùng List) để Hibernate cho phép fetch nhiều danh sách mà không lỗi MultipleBagFetchException.
 * Ngày sinh và số điện thoại chỉ dùng để tính điểm hoàn thiện khi tìm ứng viên.
 */
@Entity
@Immutable
@Table(name = "profiles")
public class ProfileEntity {

    @Id
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private UserEntity user;

    private String headline;

    @Column(columnDefinition = "text")
    private String summary;

    private String location;

    @Column(name = "desired_position")
    private String desiredPosition;

    @Column(name = "desired_work_location")
    private String desiredWorkLocation;

    @Column(name = "years_experience")
    private Integer yearsExperience;

    private String status;

    @Column(name = "is_public")
    private Boolean isPublic;

    @Column(name = "avatar_url")
    private String avatarFile;

    private String phone;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "profile")
    private Set<EducationEntity> educations = new LinkedHashSet<>();

    @OneToMany(mappedBy = "profile")
    private Set<ProfileSkillEntity> skills = new LinkedHashSet<>();

    @OneToMany(mappedBy = "profile")
    private Set<ProjectEntity> projects = new LinkedHashSet<>();

    @OneToMany(mappedBy = "profile")
    private Set<CertificateEntity> certificates = new LinkedHashSet<>();

    protected ProfileEntity() {
    }

    public Long getId() {
        return id;
    }

    public UserEntity getUser() {
        return user;
    }

    public String getHeadline() {
        return headline;
    }

    public String getSummary() {
        return summary;
    }

    public String getLocation() {
        return location;
    }

    public String getDesiredPosition() {
        return desiredPosition;
    }

    public String getDesiredWorkLocation() {
        return desiredWorkLocation;
    }

    public Integer getYearsExperience() {
        return yearsExperience;
    }

    public String getStatus() {
        return status;
    }

    public Boolean getIsPublic() {
        return isPublic;
    }

    public String getAvatarFile() {
        return avatarFile;
    }

    public Set<EducationEntity> getEducations() {
        return educations;
    }

    public Set<ProfileSkillEntity> getSkills() {
        return skills;
    }

    public Set<ProjectEntity> getProjects() {
        return projects;
    }

    public Set<CertificateEntity> getCertificates() {
        return certificates;
    }
}
