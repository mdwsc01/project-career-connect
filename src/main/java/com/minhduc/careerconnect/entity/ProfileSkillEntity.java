package com.minhduc.careerconnect.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

import org.hibernate.annotations.Immutable;

/**
 * Bảng profile_skills - chỉ đọc (task T4E7971).
 */
@Entity
@Immutable
@Table(name = "profile_skills")
public class ProfileSkillEntity {

    @EmbeddedId
    private ProfileSkillId id;

    @MapsId("profileId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_id")
    private ProfileEntity profile;

    @MapsId("skillId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "skill_id")
    private SkillEntity skill;

    /**
     * Cột TINYINT; khai báo rõ để Hibernate kiểm tra schema (ddl-auto: validate) không báo lệch kiểu.
     */
    @Column(name = "level", columnDefinition = "tinyint")
    private Integer level;

    protected ProfileSkillEntity() {
    }

    public SkillEntity getSkill() {
        return skill;
    }

    public Integer getLevel() {
        return level;
    }
}
