package com.minhduc.careerconnect.entity;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import org.hibernate.annotations.Immutable;

/**
 * Bảng certificates - chỉ đọc (task T4E7971).
 */
@Entity
@Immutable
@Table(name = "certificates")
public class CertificateEntity {

    @Id
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_id")
    private ProfileEntity profile;

    private String name;

    private String issuer;

    @Column(name = "issued_date")
    private LocalDate issuedDate;

    @Column(name = "file_stored_name")
    private String fileStoredName;

    protected CertificateEntity() {
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getIssuer() {
        return issuer;
    }

    public LocalDate getIssuedDate() {
        return issuedDate;
    }

    public boolean hasFile() {
        return fileStoredName != null;
    }
}
