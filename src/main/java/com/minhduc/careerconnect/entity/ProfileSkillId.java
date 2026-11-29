package com.minhduc.careerconnect.entity;

import java.io.Serializable;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * Khoá chính ghép (profile_id, skill_id) của bảng profile_skills.
 */
@Embeddable
public class ProfileSkillId implements Serializable {

    @Column(name = "profile_id")
    private Long profileId;

    @Column(name = "skill_id")
    private Long skillId;

    protected ProfileSkillId() {
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ProfileSkillId other)) return false;
        return Objects.equals(profileId, other.profileId) && Objects.equals(skillId, other.skillId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(profileId, skillId);
    }
}
