package com.minhduc.careerconnect.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.Immutable;

/**
 * Bảng skills - chỉ đọc (task T4E7971).
 */
@Entity
@Immutable
@Table(name = "skills")
public class SkillEntity {

    @Id
    private Long id;

    private String name;

    private String category;

    protected SkillEntity() {
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }
}
