package com.minhduc.careerconnect.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Collections;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.minhduc.careerconnect.dto.ProfileStatus;
import com.minhduc.careerconnect.exception.BusinessException;
import com.minhduc.careerconnect.repository.CertificateRepository.Certificate;
import com.minhduc.careerconnect.repository.EducationRepository.Education;
import com.minhduc.careerconnect.repository.ProfileRepository;
import com.minhduc.careerconnect.repository.ProfileRepository.MyProfile;
import com.minhduc.careerconnect.repository.ProfileSkillRepository.MySkill;
import com.minhduc.careerconnect.repository.ProjectRepository.Project;

/**
 * Unit test gửi duyệt / rút về Riêng tư (task T4E7973).
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProfileStatusServiceTest {

    private static final String EMAIL = "sv01@example.com";
    private static final long PROFILE_ID = 1L;
    private static final String LONG_SUMMARY = "Sinh viên năm cuối ngành CNTT, yêu thích lập trình backend với Java.";

    @Mock
    private ProfileRepository profileRepository;
    @Mock
    private EducationService educationService;
    @Mock
    private MySkillService mySkillService;
    @Mock
    private ProjectService projectService;
    @Mock
    private CertificateService certificateService;

    private ProfileStatusService service;

    @BeforeEach
    void setUp() {
        // Dùng calculator thật để kiểm tra đúng ngưỡng 60%
        service = new ProfileStatusService(profileRepository, educationService, mySkillService, projectService,
                certificateService, new ProfileCompletenessCalculator());
        when(profileRepository.updateStatus(anyLong(), any(), any())).thenReturn(1);
    }

    /**
     * Hồ sơ đầy đủ thông tin cơ bản (ảnh, mục tiêu, ngày sinh + SĐT, giới thiệu) = 45%.
     */
    private void givenFullProfile(String status) {
        when(profileRepository.findByOwnerEmail(EMAIL)).thenReturn(Optional.of(new MyProfile(5L, PROFILE_ID, EMAIL,
                "Nguyễn Văn An", LocalDate.of(2003, 5, 10), "0912345678", LONG_SUMMARY, "Backend Developer",
                "Hà Nội", status, false, "nguyen-van-an-01", "avatar.png")));
    }

    /**
     * Hồ sơ chỉ có vị trí + nơi làm việc mong muốn = 10%.
     */
    private void givenBareProfile(String status) {
        when(profileRepository.findByOwnerEmail(EMAIL)).thenReturn(Optional.of(new MyProfile(5L, PROFILE_ID, EMAIL,
                "Nguyễn Văn An", null, null, null, "Backend Developer", "Hà Nội", status, false,
                "nguyen-van-an-01", null)));
    }

    private void givenCounts(int educations, int skills, int projects, int certificates) {
        when(educationService.getMyEducations(EMAIL)).thenReturn(Collections.<Education>nCopies(educations, null));
        when(mySkillService.getMySkills(EMAIL)).thenReturn(Collections.<MySkill>nCopies(skills, null));
        when(projectService.getMyProjects(EMAIL)).thenReturn(Collections.<Project>nCopies(projects, null));
        when(certificateService.getMyCertificates(EMAIL)).thenReturn(Collections.<Certificate>nCopies(certificates, null));
    }

    @Test
    void submit_riengTuDuDieuKien_chuyenSangChoDuyet() {
        givenFullProfile("DRAFT");
        givenCounts(1, 3, 1, 0); // 45 + 15 + 20 + 15 = 95%

        service.submit(EMAIL);

        verify(profileRepository).updateStatus(PROFILE_ID, ProfileStatus.DRAFT, ProfileStatus.PENDING);
    }

    @Test
    void submit_dungNguong60PhanTram_duocGui() {
        givenBareProfile("DRAFT");
        givenCounts(1, 3, 1, 0); // 10 + 15 + 20 + 15 = 60%

        service.submit(EMAIL);

        verify(profileRepository).updateStatus(PROFILE_ID, ProfileStatus.DRAFT, ProfileStatus.PENDING);
    }

    @Test
    void submit_duoi60PhanTram_biChan() {
        givenBareProfile("DRAFT");
        givenCounts(1, 3, 0, 0); // 10 + 15 + 20 = 45%

        assertThatThrownBy(() -> service.submit(EMAIL))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("45%");
        verify(profileRepository, never()).updateStatus(anyLong(), any(), any());
    }

    @Test
    void submit_itHon3KyNang_biChanDuDuPhanTram() {
        givenFullProfile("DRAFT");
        givenCounts(1, 2, 1, 1); // 45 + 15 + 15 + 5 = 80% nhưng chỉ 2 kỹ năng

        assertThatThrownBy(() -> service.submit(EMAIL))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("3 kỹ năng");
        verify(profileRepository, never()).updateStatus(anyLong(), any(), any());
    }

    @Test
    void submit_biTuChoi_guiLaiDuoc() {
        givenFullProfile("REJECTED");
        givenCounts(1, 3, 1, 1);

        service.submit(EMAIL);

        verify(profileRepository).updateStatus(PROFILE_ID, ProfileStatus.REJECTED, ProfileStatus.PENDING);
    }

    @Test
    void submit_dangChoDuyet_biChan() {
        givenFullProfile("PENDING");
        givenCounts(1, 3, 1, 1);

        assertThatThrownBy(() -> service.submit(EMAIL))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("đang chờ duyệt");
        verify(profileRepository, never()).updateStatus(anyLong(), any(), any());
    }

    @Test
    void submit_daCongKhai_biChan() {
        givenFullProfile("APPROVED");
        givenCounts(1, 3, 1, 1);

        assertThatThrownBy(() -> service.submit(EMAIL)).isInstanceOf(BusinessException.class);
        verify(profileRepository, never()).updateStatus(anyLong(), any(), any());
    }

    @Test
    void submit_trangThaiVuaBiDoiOTabKhac_baoLoi() {
        givenFullProfile("DRAFT");
        givenCounts(1, 3, 1, 1);
        when(profileRepository.updateStatus(anyLong(), any(), any())).thenReturn(0);

        assertThatThrownBy(() -> service.submit(EMAIL))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("vừa thay đổi");
    }

    @Test
    void withdraw_tuCongKhaiHoacChoDuyetHoacBiTuChoi_veRiengTu() {
        givenFullProfile("APPROVED");
        service.withdraw(EMAIL);
        verify(profileRepository).updateStatus(PROFILE_ID, ProfileStatus.APPROVED, ProfileStatus.DRAFT);

        givenFullProfile("PENDING");
        service.withdraw(EMAIL);
        verify(profileRepository).updateStatus(PROFILE_ID, ProfileStatus.PENDING, ProfileStatus.DRAFT);

        givenFullProfile("REJECTED");
        service.withdraw(EMAIL);
        verify(profileRepository).updateStatus(PROFILE_ID, ProfileStatus.REJECTED, ProfileStatus.DRAFT);
    }

    @Test
    void withdraw_dangRiengTu_biChan() {
        givenFullProfile("DRAFT");

        assertThatThrownBy(() -> service.withdraw(EMAIL))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Riêng tư");
        verify(profileRepository, never()).updateStatus(anyLong(), any(), any());
    }

    @Test
    void submitBlockers_baoDungLyDo() {
        assertThat(ProfileStatusService.submitBlockers(60, 3)).isEmpty();
        assertThat(ProfileStatusService.submitBlockers(59, 3)).hasSize(1);
        assertThat(ProfileStatusService.submitBlockers(100, 2)).hasSize(1);
        assertThat(ProfileStatusService.submitBlockers(30, 0)).hasSize(2);
    }
}
