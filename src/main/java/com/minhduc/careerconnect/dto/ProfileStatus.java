package com.minhduc.careerconnect.dto;

import java.util.Set;

/**
 * Trạng thái hồ sơ sinh viên (task T4E7973). Giá trị lưu ở cột profiles.status.
 *
 * <pre>
 *   Riêng tư (DRAFT) --gửi duyệt--> Chờ duyệt (PENDING) --admin duyệt--> Công khai (APPROVED)
 *        ^                                |  \--admin từ chối--> Bị từ chối (REJECTED) --gửi lại--> Chờ duyệt
 *        +-------- rút về Riêng tư -------+-------- từ PENDING / APPROVED / REJECTED
 * </pre>
 * <p>
 * Mọi chuyển trạng thái phải qua {@link #canTransitionTo(ProfileStatus)}; chuyển sai thứ tự bị chặn.
 */
public enum ProfileStatus {

    DRAFT("Riêng tư", "secondary"),
    PENDING("Chờ duyệt", "warning"),
    APPROVED("Công khai", "success"),
    REJECTED("Bị từ chối", "danger");

    private final String label;
    private final String badge;

    ProfileStatus(String label, String badge) {
        this.label = label;
        this.badge = badge;
    }

    public String getLabel() {
        return label;
    }

    /**
     * Màu Bootstrap cho badge (text-bg-...).
     */
    public String getBadge() {
        return badge;
    }

    /**
     * Các trạng thái được phép chuyển tới từ trạng thái hiện tại.
     */
    public Set<ProfileStatus> nextStatuses() {
        return switch (this) {
            case DRAFT -> Set.of(PENDING);
            case PENDING -> Set.of(APPROVED, REJECTED, DRAFT);
            case APPROVED -> Set.of(DRAFT);
            case REJECTED -> Set.of(PENDING, DRAFT);
        };
    }

    public boolean canTransitionTo(ProfileStatus target) {
        return target != null && nextStatuses().contains(target);
    }

    /**
     * Sinh viên được gửi duyệt khi hồ sơ đang Riêng tư hoặc Bị từ chối.
     */
    public boolean canSubmit() {
        return canTransitionTo(PENDING);
    }

    /**
     * Sinh viên được rút về Riêng tư từ mọi trạng thái trừ khi đã Riêng tư.
     */
    public boolean canWithdraw() {
        return canTransitionTo(DRAFT);
    }

    /**
     * Hồ sơ chỉ hiện với đối tác khi đã được duyệt.
     */
    public boolean isPublic() {
        return this == APPROVED;
    }

    /**
     * Đọc từ DB; null hoặc giá trị lạ coi như Riêng tư (an toàn: không công khai).
     */
    public static ProfileStatus from(String value) {
        if (value == null) {
            return DRAFT;
        }
        try {
            return valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return DRAFT;
        }
    }
}
