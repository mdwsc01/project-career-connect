package com.minhduc.careerconnect.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Bảng chuyển trạng thái hồ sơ (task T4E7973). */
class ProfileStatusTest {

    @Test
    void chuyenDungThuTu_duocPhep() {
        assertThat(ProfileStatus.DRAFT.canTransitionTo(ProfileStatus.PENDING)).isTrue();
        assertThat(ProfileStatus.PENDING.canTransitionTo(ProfileStatus.APPROVED)).isTrue();
        assertThat(ProfileStatus.PENDING.canTransitionTo(ProfileStatus.REJECTED)).isTrue();
        assertThat(ProfileStatus.REJECTED.canTransitionTo(ProfileStatus.PENDING)).isTrue();
    }

    @Test
    void rutVeRiengTu_tuMoiTrangThaiTruRiengTu() {
        assertThat(ProfileStatus.PENDING.canWithdraw()).isTrue();
        assertThat(ProfileStatus.APPROVED.canWithdraw()).isTrue();
        assertThat(ProfileStatus.REJECTED.canWithdraw()).isTrue();
        assertThat(ProfileStatus.DRAFT.canWithdraw()).isFalse();
    }

    @Test
    void chuyenSaiThuTu_biChan() {
        assertThat(ProfileStatus.DRAFT.canTransitionTo(ProfileStatus.APPROVED)).isFalse(); // bỏ qua bước duyệt
        assertThat(ProfileStatus.DRAFT.canTransitionTo(ProfileStatus.REJECTED)).isFalse();
        assertThat(ProfileStatus.REJECTED.canTransitionTo(ProfileStatus.APPROVED)).isFalse(); // phải gửi lại trước
        assertThat(ProfileStatus.APPROVED.canTransitionTo(ProfileStatus.PENDING)).isFalse();
        assertThat(ProfileStatus.PENDING.canTransitionTo(ProfileStatus.PENDING)).isFalse();
        assertThat(ProfileStatus.DRAFT.canTransitionTo(null)).isFalse();
    }

    @Test
    void chiDuocGuiDuyetKhiRiengTuHoacBiTuChoi() {
        assertThat(ProfileStatus.DRAFT.canSubmit()).isTrue();
        assertThat(ProfileStatus.REJECTED.canSubmit()).isTrue();
        assertThat(ProfileStatus.PENDING.canSubmit()).isFalse();
        assertThat(ProfileStatus.APPROVED.canSubmit()).isFalse();
    }

    @Test
    void chiCongKhaiKhiDaDuyet() {
        assertThat(ProfileStatus.APPROVED.isPublic()).isTrue();
        assertThat(ProfileStatus.DRAFT.isPublic()).isFalse();
        assertThat(ProfileStatus.PENDING.isPublic()).isFalse();
        assertThat(ProfileStatus.REJECTED.isPublic()).isFalse();
    }

    @Test
    void from_docGiaTriTuDb() {
        assertThat(ProfileStatus.from("PENDING")).isEqualTo(ProfileStatus.PENDING);
        assertThat(ProfileStatus.from("approved")).isEqualTo(ProfileStatus.APPROVED);
        assertThat(ProfileStatus.from(null)).isEqualTo(ProfileStatus.DRAFT);
        assertThat(ProfileStatus.from("LA")).isEqualTo(ProfileStatus.DRAFT);
    }
}
