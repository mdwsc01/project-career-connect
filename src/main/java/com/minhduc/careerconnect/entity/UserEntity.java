package com.minhduc.careerconnect.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.Immutable;

/**
 * Bảng users - chỉ đọc, chỉ ánh xạ các cột cần cho trang xem hồ sơ (task T4E7971).
 */
@Entity
@Immutable
@Table(name = "users")
public class UserEntity {

    @Id
    private Long id;

    @Column(name = "full_name")
    private String fullName;

    protected UserEntity() {
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }
}
